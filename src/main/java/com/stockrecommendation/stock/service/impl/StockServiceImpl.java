package com.stockrecommendation.stock.service.impl;

import com.stockrecommendation.alert.repository.PriceAlertRepository;
import com.stockrecommendation.common.constant.ApiConstants;
import com.stockrecommendation.common.constant.ErrorCode;
import com.stockrecommendation.common.constant.ResponseMessages;
import com.stockrecommendation.common.exception.BadRequestException;
import com.stockrecommendation.common.exception.ConflictException;
import com.stockrecommendation.common.exception.ResourceNotFoundException;
import com.stockrecommendation.common.response.PageResponse;
import com.stockrecommendation.marketdata.entity.StockQuote;
import com.stockrecommendation.marketdata.repository.StockQuoteRepository;
import com.stockrecommendation.portfolio.repository.PortfolioHoldingRepository;
import com.stockrecommendation.portfolio.repository.PortfolioTransactionRepository;
import com.stockrecommendation.recommendation.repository.RecommendationResultRepository;
import com.stockrecommendation.stock.dto.CreateStockRequest;
import com.stockrecommendation.stock.dto.StockDetailResponse;
import com.stockrecommendation.stock.dto.StockMetadataRequest;
import com.stockrecommendation.stock.dto.StockResponse;
import com.stockrecommendation.stock.dto.UpdateStockRequest;
import com.stockrecommendation.stock.entity.Exchange;
import com.stockrecommendation.stock.entity.Industry;
import com.stockrecommendation.stock.entity.Sector;
import com.stockrecommendation.stock.entity.Stock;
import com.stockrecommendation.stock.entity.StockMetadata;
import com.stockrecommendation.stock.enumeration.MarketCapCategory;
import com.stockrecommendation.stock.mapper.StockMapper;
import com.stockrecommendation.stock.repository.ExchangeRepository;
import com.stockrecommendation.stock.repository.IndustryRepository;
import com.stockrecommendation.stock.repository.SectorRepository;
import com.stockrecommendation.stock.repository.StockMetadataRepository;
import com.stockrecommendation.stock.repository.StockRepository;
import com.stockrecommendation.stock.service.StockService;
import com.stockrecommendation.watchlist.repository.WatchlistItemRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Default implementation of {@link StockService}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StockServiceImpl implements StockService {

    private final StockRepository stockRepository;
    private final ExchangeRepository exchangeRepository;
    private final SectorRepository sectorRepository;
    private final IndustryRepository industryRepository;
    private final StockMetadataRepository stockMetadataRepository;
    private final StockQuoteRepository stockQuoteRepository;
    private final PortfolioHoldingRepository portfolioHoldingRepository;
    private final PortfolioTransactionRepository portfolioTransactionRepository;
    private final WatchlistItemRepository watchlistItemRepository;
    private final PriceAlertRepository priceAlertRepository;
    private final RecommendationResultRepository recommendationResultRepository;
    private final StockMapper stockMapper;

    @Override
    public PageResponse<StockResponse> getAllStocks(
            Boolean active,
            int page,
            int size,
            String sortBy,
            String sortDir
    ) {
        Pageable pageable = buildPageable(page, size, sortBy, sortDir);
        Page<Stock> stockPage = active != null
                ? stockRepository.findByActive(active, pageable)
                : stockRepository.findAll(pageable);
        return toPageResponse(stockPage);
    }

    @Override
    public StockResponse getStockById(UUID id) {
        Stock stock = findStockOrThrow(id);
        return stockMapper.toStockResponse(stock);
    }

    @Override
    public PageResponse<StockResponse> searchStocks(
            String keyword,
            int page,
            int size,
            String sortBy,
            String sortDir
    ) {
        if (keyword == null || keyword.isBlank()) {
            throw new BadRequestException(ErrorCode.INVALID_ARGUMENT, ResponseMessages.KEYWORD_REQUIRED);
        }
        Pageable pageable = buildPageable(page, size, sortBy, sortDir);
        String escapedKeyword = escapeLikePattern(keyword.trim());
        Page<Stock> stockPage = stockRepository.searchByKeyword(escapedKeyword, pageable);
        return toPageResponse(stockPage);
    }

    @Override
    public PageResponse<StockResponse> getStocksByExchange(
            String exchangeCode,
            int page,
            int size,
            String sortBy,
            String sortDir
    ) {
        if (exchangeCode == null || exchangeCode.isBlank()) {
            throw new BadRequestException(ErrorCode.INVALID_ARGUMENT, "Exchange code must not be blank");
        }
        String normalizedCode = exchangeCode.trim();
        if (!exchangeRepository.existsByCodeIgnoreCase(normalizedCode)) {
            throw new ResourceNotFoundException(
                    ErrorCode.EXCHANGE_NOT_FOUND,
                    "Exchange",
                    "code",
                    normalizedCode
            );
        }
        Pageable pageable = buildPageable(page, size, sortBy, sortDir);
        Page<Stock> stockPage = stockRepository.findByExchangeCodeIgnoreCase(normalizedCode, pageable);
        return toPageResponse(stockPage);
    }

    @Override
    public PageResponse<StockResponse> getStocksBySector(
            UUID sectorId,
            int page,
            int size,
            String sortBy,
            String sortDir
    ) {
        if (!sectorRepository.existsById(sectorId)) {
            throw new ResourceNotFoundException(
                    ErrorCode.SECTOR_NOT_FOUND,
                    "Sector",
                    "id",
                    sectorId
            );
        }
        Pageable pageable = buildPageable(page, size, sortBy, sortDir);
        Page<Stock> stockPage = stockRepository.findBySectorId(sectorId, pageable);
        return toPageResponse(stockPage);
    }

    @Override
    public StockDetailResponse getStockDetails(UUID id) {
        Stock stock = findStockOrThrow(id);
        StockMetadata metadata = stockMetadataRepository.findById(id).orElse(null);
        StockQuote quote = stockQuoteRepository.findById(id).orElse(null);
        return stockMapper.toStockDetailResponse(stock, metadata, quote);
    }

    @Override
    @Transactional
    public StockDetailResponse createStock(CreateStockRequest request) {
        String normalizedSymbol = normalizeSymbol(request.getSymbol());
        Exchange exchange = findExchangeOrThrow(request.getExchangeId());

        if (stockRepository.existsByExchangeIdAndSymbolIgnoreCase(exchange.getId(), normalizedSymbol)) {
            throw new ConflictException(
                    ErrorCode.STOCK_ALREADY_EXISTS,
                    String.format("Stock '%s' already exists on exchange '%s'", normalizedSymbol, exchange.getCode())
            );
        }

        Stock stock = new Stock();
        stock.setActive(request.getActive() != null ? request.getActive() : Boolean.TRUE);
        applyStockAttributes(
                stock,
                normalizedSymbol,
                request.getCompanyName(),
                exchange,
                request.getSectorId(),
                request.getIndustryId(),
                request.getInstrumentKey(),
                request.getIsin(),
                request.getMarketCap(),
                request.getMarketCapCategory()
        );

        Stock savedStock = stockRepository.save(stock);
        StockMetadata savedMetadata = upsertMetadata(savedStock, request.getMetadata());

        log.info("Created stock [{}] ({}) on exchange [{}]", savedStock.getId(), savedStock.getSymbol(), exchange.getCode());
        return stockMapper.toStockDetailResponse(savedStock, savedMetadata, null);
    }

    @Override
    @Transactional
    public StockDetailResponse updateStock(UUID id, UpdateStockRequest request) {
        Stock stock = findStockOrThrow(id);
        String normalizedSymbol = normalizeSymbol(request.getSymbol());
        Exchange exchange = findExchangeOrThrow(request.getExchangeId());

        if (stockRepository.existsByExchangeIdAndSymbolIgnoreCaseAndIdNot(exchange.getId(), normalizedSymbol, id)) {
            throw new ConflictException(
                    ErrorCode.STOCK_ALREADY_EXISTS,
                    String.format("Stock '%s' already exists on exchange '%s'", normalizedSymbol, exchange.getCode())
            );
        }

        applyStockAttributes(
                stock,
                normalizedSymbol,
                request.getCompanyName(),
                exchange,
                request.getSectorId(),
                request.getIndustryId(),
                request.getInstrumentKey(),
                request.getIsin(),
                request.getMarketCap(),
                request.getMarketCapCategory()
        );
        if (request.getActive() != null) {
            stock.setActive(request.getActive());
        }

        Stock savedStock = stockRepository.save(stock);
        StockMetadata metadata = request.getMetadata() != null
                ? upsertMetadata(savedStock, request.getMetadata())
                : stockMetadataRepository.findById(id).orElse(null);
        StockQuote quote = stockQuoteRepository.findById(id).orElse(null);

        log.info("Updated stock [{}] ({})", savedStock.getId(), savedStock.getSymbol());
        return stockMapper.toStockDetailResponse(savedStock, metadata, quote);
    }

    @Override
    @Transactional
    public StockResponse updateStockStatus(UUID id, boolean active) {
        Stock stock = findStockOrThrow(id);
        stock.setActive(active);
        Stock savedStock = stockRepository.save(stock);
        log.info("Updated status of stock [{}] ({}) to active={}", savedStock.getId(), savedStock.getSymbol(), active);
        return stockMapper.toStockResponse(savedStock);
    }

    @Override
    @Transactional
    public void deleteStock(UUID id) {
        Stock stock = findStockOrThrow(id);

        if (Boolean.TRUE.equals(stock.getActive())) {
            throw new ConflictException(
                    ErrorCode.STOCK_DELETION_NOT_ALLOWED,
                    "Active stock cannot be deleted. Deactivate the stock before deleting."
            );
        }
        if (portfolioHoldingRepository.existsByStockId(id) || portfolioTransactionRepository.existsByStockId(id)) {
            throw new ConflictException(
                    ErrorCode.STOCK_DELETION_NOT_ALLOWED,
                    "Stock cannot be deleted because it has portfolio holdings or transaction history."
            );
        }
        if (watchlistItemRepository.existsByStockId(id)
                || priceAlertRepository.existsByStockId(id)
                || recommendationResultRepository.existsByStockId(id)) {
            throw new ConflictException(
                    ErrorCode.STOCK_DELETION_NOT_ALLOWED,
                    "Stock cannot be deleted because it is referenced by watchlists, price alerts, or recommendations."
            );
        }

        stockRepository.delete(stock);
        log.info("Deleted stock [{}] ({})", stock.getId(), stock.getSymbol());
    }

    private void applyStockAttributes(
            Stock stock,
            String normalizedSymbol,
            String companyName,
            Exchange exchange,
            UUID sectorId,
            UUID industryId,
            String instrumentKey,
            String isin,
            BigDecimal marketCap,
            MarketCapCategory marketCapCategory
    ) {
        Sector sector = resolveSector(sectorId);
        Industry industry = resolveIndustry(industryId, sector);
        if (sector == null && industry != null) {
            sector = industry.getSector();
        }

        stock.setSymbol(normalizedSymbol);
        stock.setCompanyName(companyName.trim());
        stock.setExchange(exchange);
        stock.setSector(sector);
        stock.setIndustry(industry);
        stock.setInstrumentKey(trimToNull(instrumentKey));
        stock.setIsin(trimToNull(isin));
        stock.setMarketCap(marketCap);
        stock.setMarketCapCategory(marketCapCategory);
    }

    private Exchange findExchangeOrThrow(UUID exchangeId) {
        return exchangeRepository.findById(exchangeId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.EXCHANGE_NOT_FOUND,
                        "Exchange",
                        "id",
                        exchangeId
                ));
    }

    private Sector resolveSector(UUID sectorId) {
        if (sectorId == null) {
            return null;
        }
        return sectorRepository.findById(sectorId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.SECTOR_NOT_FOUND,
                        "Sector",
                        "id",
                        sectorId
                ));
    }

    private Industry resolveIndustry(UUID industryId, Sector sector) {
        if (industryId == null) {
            return null;
        }
        Industry industry = industryRepository.findById(industryId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.INDUSTRY_NOT_FOUND,
                        "Industry",
                        "id",
                        industryId
                ));
        if (sector != null && !industry.getSector().getId().equals(sector.getId())) {
            throw new BadRequestException(
                    ErrorCode.INVALID_ARGUMENT,
                    "Selected industry does not belong to the specified sector"
            );
        }
        return industry;
    }

    private StockMetadata upsertMetadata(Stock stock, StockMetadataRequest request) {
        if (request == null) {
            return null;
        }
        StockMetadata metadata = stockMetadataRepository.findById(stock.getId())
                .orElseGet(() -> StockMetadata.builder().stock(stock).build());
        metadata.setWebsite(trimToNull(request.getWebsite()));
        metadata.setDescription(trimToNull(request.getDescription()));
        metadata.setLogoUrl(trimToNull(request.getLogoUrl()));
        metadata.setListingDate(request.getListingDate());
        metadata.setMetadata(request.getMetadata() != null ? new HashMap<>(request.getMetadata()) : new HashMap<>());
        return stockMetadataRepository.save(metadata);
    }

    private Stock findStockOrThrow(UUID id) {
        return stockRepository.findWithAssociationsById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.STOCK_NOT_FOUND,
                        "Stock",
                        "id",
                        id
                ));
    }

    private PageResponse<StockResponse> toPageResponse(Page<Stock> stockPage) {
        List<StockResponse> content = stockPage.getContent()
                .stream()
                .map(stockMapper::toStockResponse)
                .toList();
        return PageResponse.from(stockPage, content);
    }

    private Pageable buildPageable(int page, int size, String sortBy, String sortDir) {
        if (page < 0) {
            throw new BadRequestException(ErrorCode.INVALID_ARGUMENT, "Page index must not be less than 0");
        }
        if (size < 1 || size > ApiConstants.MAX_PAGE_SIZE) {
            throw new BadRequestException(
                    ErrorCode.INVALID_ARGUMENT,
                    String.format("Page size must be between 1 and %d", ApiConstants.MAX_PAGE_SIZE)
            );
        }
        if (sortBy == null || !ApiConstants.ALLOWED_STOCK_SORT_FIELDS.contains(sortBy)) {
            throw new BadRequestException(
                    ErrorCode.INVALID_ARGUMENT,
                    String.format("%s: '%s'", ResponseMessages.INVALID_SORT_FIELD, sortBy),
                    Map.of("allowedSortFields", ApiConstants.ALLOWED_STOCK_SORT_FIELDS)
            );
        }

        Sort.Direction direction;
        if (ApiConstants.SORT_ASC.equalsIgnoreCase(sortDir)) {
            direction = Sort.Direction.ASC;
        } else if (ApiConstants.SORT_DESC.equalsIgnoreCase(sortDir)) {
            direction = Sort.Direction.DESC;
        } else {
            throw new BadRequestException(ErrorCode.INVALID_ARGUMENT, ResponseMessages.INVALID_SORT_DIRECTION);
        }

        return PageRequest.of(page, size, Sort.by(direction, sortBy));
    }

    private String normalizeSymbol(String symbol) {
        return symbol.trim().toUpperCase(Locale.ROOT);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String escapeLikePattern(String value) {
        return value
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
    }
}
