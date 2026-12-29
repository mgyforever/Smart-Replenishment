package com.chainfresh.replenish.supplier;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.chainfresh.replenish.common.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/suppliers")
public class SupplierController {

    private final SupplierMapper supplierMapper;

    public SupplierController(SupplierMapper supplierMapper) {
        this.supplierMapper = supplierMapper;
    }

    @GetMapping
    public ApiResponse<List<Supplier>> list() {
        return ApiResponse.ok(supplierMapper.selectList(Wrappers.<Supplier>lambdaQuery()
                .eq(Supplier::getIsActive, true).orderByAsc(Supplier::getId)));
    }
}
