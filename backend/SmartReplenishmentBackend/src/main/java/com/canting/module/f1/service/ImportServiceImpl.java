package com.canting.module.f1.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.canting.common.exception.BizException;
import com.canting.common.exception.ErrorCode;
import com.canting.common.security.CurrentUser;
import com.canting.common.security.CurrentUserHolder;
import com.canting.module.f1.dto.ImportExceptionDto;
import com.canting.module.f1.dto.ImportResult;
import com.canting.module.f1.entity.ImportException;
import com.canting.module.f1.entity.SalesDailySnapshot;
import com.canting.module.f1.entity.Sku;
import com.canting.module.f1.entity.Store;
import com.canting.module.f1.mapper.ImportExceptionMapper;
import com.canting.module.f1.mapper.SalesDailySnapshotMapper;
import com.canting.module.f1.mapper.SkuMapper;
import com.canting.module.f1.mapper.StoreMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** POS CSV 导入、UC-15 修正/丢弃/重导实现。 */
@Service
@RequiredArgsConstructor
public class ImportServiceImpl implements ImportService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024;
    private static final int MAX_RAW_PAYLOAD = 500;
    private static final int MAX_ERROR_MSG = 200;
    private static final List<String> REQUIRED = List.of(
            "store_code", "sku_code", "sale_date", "qty_sold", "sales_amount", "source_type");
    private static final Pattern STORE_CODE = Pattern.compile("\"(?:storeCode|store_code)\"\\s*:\\s*\"([^\"]*)\"");

    private final SalesDailySnapshotMapper snapshotMapper;
    private final ImportExceptionMapper exceptionMapper;
    private final StoreMapper storeMapper;
    private final SkuMapper skuMapper;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public ImportResult importSales(MultipartFile file, String batchNo, Long storeId, LocalDate saleDate) {
        DataScope.requireImport();
        checkBatchNo(batchNo);
        if (storeId == null || saleDate == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "storeId 与 saleDate 必填");
        }
        if (saleDate.isAfter(LocalDate.now(ZONE))) {
            throw new BizException(ErrorCode.BIZ_RULE, "营业日不能晚于今天");
        }
        Store store = storeMapper.selectById(storeId);
        if (store == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "门店不存在");
        }
        if (!"ENABLED".equals(store.getStatus())) {
            throw new BizException(ErrorCode.BIZ_RULE, "门店已停用");
        }
        FileData data = readFile(file);
        if (batchExists(batchNo)) {
            return new ImportResult(batchNo, data.received(), snapshotsOf(batchNo), unresolvedOf(batchNo), true);
        }
        for (CsvLine line : data.lines()) {
            try {
                ValidatedLine valid = validate(line.payload(), store.getStoreId(), saleDate, true);
                SalesDailySnapshot snapshot = new SalesDailySnapshot();
                snapshot.setStoreId(valid.storeId());
                snapshot.setSkuId(valid.skuId());
                snapshot.setSaleDate(valid.saleDate());
                snapshot.setQtySold(valid.qty());
                snapshot.setSalesAmount(valid.amount());
                snapshot.setBatchNo(batchNo);
                snapshot.setRowStatus("SUCCESS");
                snapshotMapper.insert(snapshot);
            } catch (LineException e) {
                insertException(batchNo, line.sourceRowNo(), e.code, e.getMessage(), line.payload(), null);
            }
        }
        return new ImportResult(batchNo, data.received(), snapshotsOf(batchNo), unresolvedOf(batchNo), false);
    }

    @Override
    public List<ImportExceptionDto> exceptions(String batchNo, String rowStatus) {
        DataScope.requireExceptionRole();
        if (rowStatus != null && !rowStatus.isBlank() && !Set.of("OPEN", "FIXED", "DISCARDED").contains(rowStatus)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "rowStatus 只能是 OPEN/FIXED/DISCARDED");
        }
        LambdaQueryWrapper<ImportException> qw = new LambdaQueryWrapper<ImportException>()
                .orderByAsc(ImportException::getBatchNo)
                .orderByAsc(ImportException::getSourceRowNo);
        if (batchNo != null && !batchNo.isBlank()) {
            qw.eq(ImportException::getBatchNo, batchNo);
        }
        if (rowStatus != null && !rowStatus.isBlank()) {
            qw.eq(ImportException::getRowStatus, rowStatus);
        }
        List<ImportException> rows = exceptionMapper.selectList(qw);
        CurrentUser user = CurrentUserHolder.get();
        if ("MANAGER".equals(user.role())) {
            rows = rows.stream().filter(row -> {
                Long storeId = exceptionStoreId(row);
                return storeId != null && user.storeIds().contains(storeId);
            }).toList();
        }
        return rows.stream().map(this::toDto).toList();
    }

    @Override
    @Transactional
    public ImportExceptionDto fixException(Long exceptionId, JsonNode correctedPayload) {
        DataScope.requireExceptionRole();
        ImportException row = exceptionMapper.selectById(exceptionId);
        if (row == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "异常行不存在");
        }
        if ("DISCARDED".equals(row.getRowStatus())) {
            throw new BizException(ErrorCode.CONFLICT, "已丢弃的异常行不能修正");
        }
        requireManagerAccess(row);
        JsonNode node = correctedPayload;
        if (node == null) {
            throw new BizException(ErrorCode.BIZ_RULE, "correctedPayload 必填");
        }
        if (node.isTextual()) {
            try {
                node = objectMapper.readTree(node.asText());
            } catch (Exception e) {
                throw new BizException(ErrorCode.BIZ_RULE, "correctedPayload 必须是 JSON 对象");
            }
        }
        if (node == null || !node.isObject()) {
            throw new BizException(ErrorCode.BIZ_RULE, "correctedPayload 必须是 JSON 对象");
        }
        String corrected;
        try {
            corrected = objectMapper.writeValueAsString(node);
        } catch (Exception e) {
            throw new BizException(ErrorCode.BIZ_RULE, "correctedPayload 无法序列化");
        }
        if (corrected.length() > MAX_RAW_PAYLOAD) {
            throw new BizException(ErrorCode.BIZ_RULE, "修正后的行内容超过 500 字符");
        }
        row.setCorrectedPayload(corrected);
        row.setRowStatus("FIXED");
        exceptionMapper.updateById(row);
        return toDto(row);
    }

    @Override
    @Transactional
    public void discardException(Long exceptionId) {
        DataScope.requireExceptionRole();
        ImportException row = exceptionMapper.selectById(exceptionId);
        if (row == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "异常行不存在");
        }
        requireManagerAccess(row);
        row.setRowStatus("DISCARDED");
        exceptionMapper.updateById(row);
    }

    @Override
    @Transactional
    public ImportResult reimport(String batchNo) {
        DataScope.requireImport();
        checkBatchNo(batchNo);
        List<ImportException> fixed = exceptionMapper.selectList(new LambdaQueryWrapper<ImportException>()
                .eq(ImportException::getBatchNo, batchNo)
                .eq(ImportException::getRowStatus, "FIXED")
                .orderByAsc(ImportException::getSourceRowNo));
        if (fixed.isEmpty()) {
            throw new BizException(ErrorCode.CONFLICT, "当前批次没有待重导的修正行");
        }
        int success = 0;
        int exception = 0;
        for (ImportException row : fixed) {
            try {
                Map<String, Object> payload = parsePayload(row.getCorrectedPayload());
                ValidatedLine valid = validate(payload, null, null, false);
                boolean exists = snapshotMapper.selectCount(new LambdaQueryWrapper<SalesDailySnapshot>()
                        .eq(SalesDailySnapshot::getStoreId, valid.storeId())
                        .eq(SalesDailySnapshot::getSkuId, valid.skuId())
                        .eq(SalesDailySnapshot::getSaleDate, valid.saleDate())) > 0;
                if (!exists) {
                    SalesDailySnapshot snapshot = new SalesDailySnapshot();
                    snapshot.setStoreId(valid.storeId());
                    snapshot.setSkuId(valid.skuId());
                    snapshot.setSaleDate(valid.saleDate());
                    snapshot.setQtySold(valid.qty());
                    snapshot.setSalesAmount(valid.amount());
                    snapshot.setBatchNo(batchNo);
                    snapshot.setRowStatus("SUCCESS");
                    snapshotMapper.insert(snapshot);
                }
                success++;
            } catch (LineException e) {
                exception++;
                row.setRowStatus("OPEN");
                row.setErrorCode(e.code);
                row.setErrorMsg(truncate(e.getMessage(), MAX_ERROR_MSG));
                exceptionMapper.updateById(row);
            }
        }
        return new ImportResult(batchNo, fixed.size(), success, exception, false);
    }

    // ------------------------------------------------------------ 文件读取与解析
    private FileData readFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ErrorCode.BIZ_RULE, "POS 文件不能为空");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BizException(ErrorCode.BIZ_RULE, "POS 文件不能超过 10MB");
        }
        String name = file.getOriginalFilename();
        if (name == null || !name.toLowerCase().endsWith(".csv")) {
            throw new BizException(ErrorCode.BIZ_RULE, "仅支持 .csv 文件");
        }
        String text;
        try {
            byte[] bytes = file.getBytes();
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException e) {
            throw new BizException(ErrorCode.BIZ_RULE, "CSV 文件必须是 UTF-8 编码");
        } catch (Exception e) {
            throw new BizException(ErrorCode.BIZ_RULE, "读取 CSV 文件失败");
        }
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1);
        }
        List<List<String>> rows = parseCsv(text);
        if (rows.isEmpty()) {
            throw new BizException(ErrorCode.BIZ_RULE, "CSV 文件不能为空");
        }
        List<String> header = rows.get(0).stream().map(String::trim).toList();
        Map<String, Integer> index = new LinkedHashMap<>();
        for (int i = 0; i < header.size(); i++) {
            String h = header.get(i);
            if (index.put(h, i) != null) {
                throw new BizException(ErrorCode.BIZ_RULE, "CSV 表头存在重复列：" + h);
            }
        }
        for (String required : REQUIRED) {
            if (!index.containsKey(required)) {
                throw new BizException(ErrorCode.BIZ_RULE, "CSV 表头缺少必需列：" + required);
            }
        }
        List<CsvLine> lines = new ArrayList<>();
        for (int i = 1; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            if (row.stream().allMatch(String::isBlank)) {
                continue;
            }
            Map<String, Object> payload = new LinkedHashMap<>();
            put(payload, row, index, "storeCode", "store_code");
            put(payload, row, index, "skuCode", "sku_code");
            put(payload, row, index, "saleDate", "sale_date");
            put(payload, row, index, "qtySold", "qty_sold");
            put(payload, row, index, "salesAmount", "sales_amount");
            put(payload, row, index, "sourceType", "source_type");
            put(payload, row, index, "externalBatchNo", "external_batch_no");
            lines.add(new CsvLine(i + 1, payload));
        }
        if (lines.isEmpty()) {
            throw new BizException(ErrorCode.BIZ_RULE, "CSV 至少包含一行数据");
        }
        return new FileData(lines.size(), lines);
    }

    private static void put(Map<String, Object> target, List<String> row, Map<String, Integer> index,
                            String camel, String snake) {
        Integer i = index.get(snake);
        if (i != null) {
            target.put(camel, i < row.size() ? row.get(i) : "");
        }
    }

    /** 手写 CSV 解析：支持 UTF-8（由调用方校验）、双引号转义、引号内逗号/换行、BOM 已去除。 */
    private static List<List<String>> parseCsv(String text) {
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quoted) {
                if (c == '"') {
                    if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else {
                        quoted = false;
                    }
                } else {
                    field.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                row.add(field.toString());
                field.setLength(0);
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') {
                    i++;
                }
                row.add(field.toString());
                field.setLength(0);
                rows.add(row);
                row = new ArrayList<>();
            } else {
                field.append(c);
            }
        }
        if (quoted) {
            throw new BizException(ErrorCode.BIZ_RULE, "CSV 引号未闭合");
        }
        if (field.length() > 0 || !row.isEmpty()) {
            row.add(field.toString());
            rows.add(row);
        }
        return rows;
    }

    // ------------------------------------------------------------ 行校验
    private ValidatedLine validate(Map<String, Object> p, Long expectedStoreId, LocalDate expectedDate,
                                   boolean checkDuplicate) {
        String storeCode = requiredText(p, "storeCode", "store_code", "store_code");
        String skuCode = requiredText(p, "skuCode", "sku_code", "sku_code");
        String dateText = requiredText(p, "saleDate", "sale_date", "sale_date");
        String qtyText = requiredText(p, "qtySold", "qty_sold", "qty_sold");
        String amountText = requiredText(p, "salesAmount", "sales_amount", "sales_amount");
        String sourceType = requiredText(p, "sourceType", "source_type", "source_type");
        if (!"POS".equals(sourceType)) {
            throw new LineException("SOURCE_TYPE_INVALID", "source_type 必须为 POS");
        }
        LocalDate saleDate;
        try {
            saleDate = LocalDate.parse(dateText);
        } catch (Exception e) {
            throw new LineException("INVALID_DATE", "营业日格式必须为 yyyy-MM-dd");
        }
        if (expectedDate != null && !expectedDate.equals(saleDate)) {
            throw new LineException("DATE_MISMATCH", "营业日必须等于导入请求的 saleDate");
        }
        if (saleDate.isAfter(LocalDate.now(ZONE))) {
            throw new LineException("FUTURE_DATE", "营业日不能晚于今天");
        }
        BigDecimal qty = decimal(qtyText, "INVALID_QTY", "销售数量必须为数字");
        if (qty.compareTo(BigDecimal.ZERO) < 0) {
            throw new LineException("NEG_QTY", "销售数量不能为负数");
        }
        if (qty.compareTo(new BigDecimal("1000000000")) >= 0) {
            throw new LineException("INVALID_QTY", "销售数量超出范围");
        }
        BigDecimal amount = decimal(amountText, "INVALID_AMOUNT", "销售金额必须为数字");
        if (amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new LineException("NEG_AMOUNT", "销售金额不能为负数");
        }
        if (amount.compareTo(new BigDecimal("10000000000")) >= 0) {
            throw new LineException("INVALID_AMOUNT", "销售金额超出范围");
        }
        Store store = storeMapper.selectOne(new LambdaQueryWrapper<Store>().eq(Store::getStoreCode, storeCode));
        if (store == null) {
            throw new LineException("STORE_NOT_FOUND", "门店编码不存在：" + storeCode);
        }
        if (!"ENABLED".equals(store.getStatus())) {
            throw new LineException("STORE_DISABLED", "门店已停用：" + storeCode);
        }
        if (expectedStoreId != null && !expectedStoreId.equals(store.getStoreId())) {
            throw new LineException("STORE_MISMATCH", "门店编码与导入请求的 storeId 不一致");
        }
        Sku sku = skuMapper.selectOne(new LambdaQueryWrapper<Sku>().eq(Sku::getSkuCode, skuCode));
        if (sku == null || !"ENABLED".equals(sku.getStatus())) {
            throw new LineException("SKU_NOT_FOUND", "SKU 不存在或已停用：" + skuCode);
        }
        if (checkDuplicate && snapshotMapper.selectCount(new LambdaQueryWrapper<SalesDailySnapshot>()
                .eq(SalesDailySnapshot::getStoreId, store.getStoreId())
                .eq(SalesDailySnapshot::getSkuId, sku.getSkuId())
                .eq(SalesDailySnapshot::getSaleDate, saleDate)) > 0) {
            throw new LineException("DUPLICATE_SNAPSHOT", "同门店+SKU+营业日的快照已存在");
        }
        return new ValidatedLine(store.getStoreId(), sku.getSkuId(), saleDate, qty, amount);
    }

    private static String requiredText(Map<String, Object> p, String camel, String snake, String display) {
        String value = text(p, camel, snake);
        if (value == null || value.isBlank()) {
            throw new LineException("MISSING_FIELD", "缺少必填字段：" + display);
        }
        return value.trim();
    }

    private static BigDecimal decimal(String text, String code, String message) {
        try {
            return new BigDecimal(text);
        } catch (Exception e) {
            throw new LineException(code, message);
        }
    }

    private static String text(Map<String, Object> p, String camel, String snake) {
        Object value = p.get(camel);
        if (value == null) {
            value = p.get(snake);
        }
        return value == null ? null : String.valueOf(value);
    }

    // ------------------------------------------------------------ 异常/重导辅助
    private void insertException(String batchNo, int rowNo, String code, String message,
                                 Map<String, Object> rawPayload, String corrected) {
        ImportException row = new ImportException();
        row.setBatchNo(batchNo);
        row.setSourceRowNo(rowNo);
        row.setErrorCode(code);
        row.setErrorMsg(truncate(message, MAX_ERROR_MSG));
        try {
            row.setRawPayload(truncate(objectMapper.writeValueAsString(rawPayload), MAX_RAW_PAYLOAD));
        } catch (Exception e) {
            row.setRawPayload(null);
        }
        row.setCorrectedPayload(corrected);
        row.setRowStatus("OPEN");
        exceptionMapper.insert(row);
    }

    private boolean batchExists(String batchNo) {
        return snapshotMapper.selectCount(new LambdaQueryWrapper<SalesDailySnapshot>()
                .eq(SalesDailySnapshot::getBatchNo, batchNo)) > 0
                || exceptionMapper.selectCount(new LambdaQueryWrapper<ImportException>()
                .eq(ImportException::getBatchNo, batchNo)) > 0;
    }

    private int snapshotsOf(String batchNo) {
        return Math.toIntExact(snapshotMapper.selectCount(new LambdaQueryWrapper<SalesDailySnapshot>()
                .eq(SalesDailySnapshot::getBatchNo, batchNo)));
    }

    /** 未解决异常：OPEN，或 FIXED 且尚无快照；DISCARDED 不计。 */
    private int unresolvedOf(String batchNo) {
        List<ImportException> rows = exceptionMapper.selectList(new LambdaQueryWrapper<ImportException>()
                .eq(ImportException::getBatchNo, batchNo));
        int count = 0;
        for (ImportException row : rows) {
            if ("DISCARDED".equals(row.getRowStatus())) {
                continue;
            }
            if ("OPEN".equals(row.getRowStatus())) {
                count++;
                continue;
            }
            try {
                Map<String, Object> p = parsePayload(row.getCorrectedPayload());
                String storeCode = text(p, "storeCode", "store_code");
                String skuCode = text(p, "skuCode", "sku_code");
                String dateText = text(p, "saleDate", "sale_date");
                Store store = storeCode == null ? null : storeMapper.selectOne(
                        new LambdaQueryWrapper<Store>().eq(Store::getStoreCode, storeCode));
                Sku sku = skuCode == null ? null : skuMapper.selectOne(
                        new LambdaQueryWrapper<Sku>().eq(Sku::getSkuCode, skuCode));
                if (store == null || sku == null || dateText == null) {
                    count++;
                    continue;
                }
                LocalDate date = LocalDate.parse(dateText);
                if (snapshotMapper.selectCount(new LambdaQueryWrapper<SalesDailySnapshot>()
                        .eq(SalesDailySnapshot::getStoreId, store.getStoreId())
                        .eq(SalesDailySnapshot::getSkuId, sku.getSkuId())
                        .eq(SalesDailySnapshot::getSaleDate, date)) == 0) {
                    count++;
                }
            } catch (Exception e) {
                count++;
            }
        }
        return count;
    }

    private Map<String, Object> parsePayload(String payload) {
        if (payload == null || payload.isBlank()) {
            throw new LineException("MISSING_FIELD", "修正后的行内容为空");
        }
        try {
            JsonNode node = objectMapper.readTree(payload);
            if (node == null || !node.isObject()) {
                throw new LineException("MISSING_FIELD", "修正后的行内容必须是 JSON 对象");
            }
            return objectMapper.convertValue(node, new TypeReference<Map<String, Object>>() {
            });
        } catch (LineException e) {
            throw e;
        } catch (Exception e) {
            throw new LineException("MISSING_FIELD", "修正后的行内容不是合法 JSON");
        }
    }

    private Long exceptionStoreId(ImportException row) {
        String payload = row.getCorrectedPayload() != null && !row.getCorrectedPayload().isBlank()
                ? row.getCorrectedPayload() : row.getRawPayload();
        if (payload == null || payload.isBlank()) {
            return null;
        }
        String code = null;
        try {
            JsonNode node = objectMapper.readTree(payload);
            if (node != null && node.isObject()) {
                Map<String, Object> p = objectMapper.convertValue(node, new TypeReference<Map<String, Object>>() {
                });
                code = text(p, "storeCode", "store_code");
            }
        } catch (Exception ignored) {
            // raw_payload 超过 500 字符时可能被截断，尝试正则提取门店编码。
        }
        if (code == null || code.isBlank()) {
            Matcher m = STORE_CODE.matcher(payload);
            if (m.find()) {
                code = m.group(1);
            }
        }
        if (code == null || code.isBlank()) {
            return null;
        }
        Store store = storeMapper.selectOne(new LambdaQueryWrapper<Store>().eq(Store::getStoreCode, code));
        return store == null ? null : store.getStoreId();
    }

    private void requireManagerAccess(ImportException row) {
        CurrentUser user = CurrentUserHolder.get();
        if (!"MANAGER".equals(user.role())) {
            return;
        }
        Long storeId = exceptionStoreId(row);
        if (storeId == null || !user.storeIds().contains(storeId)) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权处理该门店的导入异常");
        }
    }

    private ImportExceptionDto toDto(ImportException row) {
        return new ImportExceptionDto(row.getExceptionId(), row.getBatchNo(), row.getSourceRowNo(),
                row.getErrorCode(), row.getErrorMsg(), row.getRawPayload(), row.getCorrectedPayload(),
                row.getRowStatus());
    }

    private static void checkBatchNo(String batchNo) {
        if (batchNo == null || batchNo.isBlank()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "batchNo 必填");
        }
        if (batchNo.length() > 40) {
            throw new BizException(ErrorCode.BIZ_RULE, "batchNo 不能超过 40 个字符");
        }
    }

    private static String truncate(String s, int max) {
        if (s == null || s.length() <= max) {
            return s;
        }
        return s.substring(0, max);
    }

    private record FileData(int received, List<CsvLine> lines) {
    }

    private record CsvLine(int sourceRowNo, Map<String, Object> payload) {
    }

    private record ValidatedLine(Long storeId, Long skuId, LocalDate saleDate, BigDecimal qty, BigDecimal amount) {
    }

    private static class LineException extends RuntimeException {
        private final String code;

        LineException(String code, String message) {
            super(message);
            this.code = code;
        }
    }
}
