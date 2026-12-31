package com.canting.module.f1.service;

import com.canting.module.f1.dto.ImportExceptionDto;
import com.canting.module.f1.dto.ImportResult;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

/** POS 导入、修正与重导（F1 UC-14/UC-15）。 */
public interface ImportService {

    ImportResult importSales(MultipartFile file, String batchNo, Long storeId, LocalDate saleDate);

    List<ImportExceptionDto> exceptions(String batchNo, String rowStatus);

    ImportExceptionDto fixException(Long exceptionId, JsonNode correctedPayload);

    void discardException(Long exceptionId);

    ImportResult reimport(String batchNo);
}
