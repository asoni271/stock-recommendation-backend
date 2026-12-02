package com.stockrecommendation.stock.service;

import com.stockrecommendation.common.response.PageResponse;
import com.stockrecommendation.stock.dto.CreateStockRequest;
import com.stockrecommendation.stock.dto.StockDetailResponse;
import com.stockrecommendation.stock.dto.StockResponse;
import com.stockrecommendation.stock.dto.UpdateStockRequest;

import java.util.UUID;

/**
 * Service contract for querying and managing stocks and associated market/company details.
 */
public interface StockService {

    PageResponse<StockResponse> getAllStocks(Boolean active, int page, int size, String sortBy, String sortDir);

    StockResponse getStockById(UUID id);

    PageResponse<StockResponse> searchStocks(String keyword, int page, int size, String sortBy, String sortDir);

    PageResponse<StockResponse> getStocksByExchange(String exchangeCode, int page, int size, String sortBy, String sortDir);

    PageResponse<StockResponse> getStocksBySector(UUID sectorId, int page, int size, String sortBy, String sortDir);

    StockDetailResponse getStockDetails(UUID id);

    StockDetailResponse createStock(CreateStockRequest request);

    StockDetailResponse updateStock(UUID id, UpdateStockRequest request);

    StockResponse updateStockStatus(UUID id, boolean active);

    void deleteStock(UUID id);
}
