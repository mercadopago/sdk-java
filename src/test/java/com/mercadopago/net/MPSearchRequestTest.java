package com.mercadopago.net;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class MPSearchRequestTest {
  @Test
  void optionalPaginationDoesNotAddNullParameters() throws Exception {
    Map<String, Object> filters = new HashMap<>();
    filters.put("page", 1);
    filters.put("page_size", 2);
    MPSearchRequest request = MPSearchRequest.builder().filters(filters).build();
    Assertions.assertEquals(filters, request.getParameters());
    String url = UrlFormatter.format("/v1/orders", request.getParameters());
    Assertions.assertTrue(url.contains("page=1"));
    Assertions.assertTrue(url.contains("page_size=2"));
    Assertions.assertFalse(url.contains("limit="));
    Assertions.assertFalse(url.contains("offset="));
    Assertions.assertTrue(MPSearchRequest.builder().build().getParameters().isEmpty());
  }

  @Test
  void explicitFilterStillOverridesPaginationAndZeroIsRetained() throws Exception {
    Map<String, Object> filters = new HashMap<>();
    filters.put("limit", 2);
    MPSearchRequest request = MPSearchRequest.builder().limit(10).offset(0).filters(filters).build();
    Assertions.assertEquals(2, request.getParameters().get("limit"));
    Assertions.assertEquals(0, request.getParameters().get("offset"));
    Assertions.assertTrue(UrlFormatter.format("/v1/orders", request.getParameters()).contains("offset=0"));
    Assertions.assertFalse(filters.containsKey("offset"));
  }
}
