package com.stockrecommendation.recommendation.client;

import com.stockrecommendation.recommendation.config.RestClientConfig;
import com.stockrecommendation.recommendation.dto.RecommendationRequest;
import com.stockrecommendation.recommendation.dto.RecommendationResponse;
import com.stockrecommendation.recommendation.dto.StockActivityRequest;
import com.stockrecommendation.recommendation.dto.StockFeatureRequest;
import com.stockrecommendation.recommendation.properties.MlServiceProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class RecommendationMlClientTest {

    @Test
    void recommendationRestClient_buildsWithoutBuilderBean() {
        RestClientConfig config = new RestClientConfig();
        ObjectProvider<RestClient.Builder> emptyProvider =
                new StaticListableBeanFactory().getBeanProvider(RestClient.Builder.class);

        RestClient client = config.recommendationRestClient(
                emptyProvider,
                new MlServiceProperties("http://localhost:8000")
        );

        assertThat(client).isNotNull();
    }

    @Test
    void getRecommendations_postsExpectedJsonPayloadAndParsesResponse() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://localhost:8000");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        RecommendationMlClient client = new RecommendationMlClient(builder.build());

        server.expect(requestTo("http://localhost:8000/recommendations"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.user_id").value("user-123"))
                .andExpect(jsonPath("$.top_n").value(5))
                .andExpect(jsonPath("$.activities[0].stock_symbol").value("RELIANCE"))
                .andExpect(jsonPath("$.activities[0].activity_type").value("STOCK_VIEWED"))
                .andExpect(jsonPath("$.activities[0].occurred_at").value("2026-12-03T10:00:00Z"))
                .andExpect(jsonPath("$.stocks[0].stock_symbol").value("RELIANCE"))
                .andExpect(jsonPath("$.stocks[0].sector").value("Energy"))
                .andExpect(jsonPath("$.stocks[0].industry").value("Oil, Gas & Consumable Fuels"))
                .andExpect(jsonPath("$.stocks[0].market_cap_category").value("LARGE"))
                .andExpect(jsonPath("$.activity_weights.STOCK_VIEWED").value(1.0))
                .andExpect(jsonPath("$.activity_weights.WATCHLIST_REMOVED").value(-5.0))
                .andRespond(withSuccess("""
                        {
                          "user_id": "user-123",
                          "recommendations": [
                            {
                              "stock_symbol": "TCS",
                              "score": 0.945
                            },
                            {
                              "stock_symbol": "INFY",
                              "score": 0.875
                            }
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        RecommendationRequest request = new RecommendationRequest(
                "user-123",
                List.of(new StockActivityRequest(
                        "RELIANCE",
                        "STOCK_VIEWED",
                        Instant.parse("2026-12-03T10:00:00Z")
                )),
                List.of(new StockFeatureRequest(
                        "RELIANCE",
                        "Reliance Industries Limited",
                        "INE002A01018",
                        "Energy",
                        "Oil, Gas & Consumable Fuels",
                        "LARGE"
                )),
                Map.of(
                        "STOCK_VIEWED", new BigDecimal("1.0000"),
                        "WATCHLIST_REMOVED", new BigDecimal("-5.0000")
                ),
                5
        );

        RecommendationResponse response = client.getRecommendations(request);

        server.verify();
        assertThat(response).isNotNull();
        assertThat(response.user_id()).isEqualTo("user-123");
        assertThat(response.recommendations()).hasSize(2);
        assertThat(response.recommendations().get(0).stock_symbol()).isEqualTo("TCS");
        assertThat(response.recommendations().get(0).score()).isEqualByComparingTo(new BigDecimal("0.945"));
        assertThat(response.recommendations().get(1).stock_symbol()).isEqualTo("INFY");
        assertThat(response.recommendations().get(1).score()).isEqualByComparingTo(new BigDecimal("0.875"));
    }
}
