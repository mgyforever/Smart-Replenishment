package com.canting.module.f1.service;

import com.canting.common.dto.StoreDto;
import com.canting.module.f1.dto.AssortmentSaveRequest;
import com.canting.module.f1.dto.StoreSaveRequest;

/** 门店及在售清单维护（F1 写接口）。 */
public interface StoreService {

    StoreDto create(StoreSaveRequest request);

    StoreDto update(Long storeId, StoreSaveRequest request);

    void saveAssortment(AssortmentSaveRequest request);
}
