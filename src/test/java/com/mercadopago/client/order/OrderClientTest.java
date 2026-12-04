package com.mercadopago.client.order;

import static com.mercadopago.helper.MockHelper.generateHttpResponseFromFile;
import static org.mockito.ArgumentMatchers.any;

import com.google.gson.JsonObject;
import com.mercadopago.BaseClientTest;
import com.mercadopago.exceptions.MPApiException;
import com.mercadopago.exceptions.MPException;
import com.mercadopago.helper.MockHelper;
import com.mercadopago.net.HttpStatus;
import com.mercadopago.net.MPSearchRequest;
import com.mercadopago.resources.order.Order;
import com.mercadopago.resources.order.OrderSearchResponse;
import com.mercadopago.resources.order.OrderTransaction;
import com.mercadopago.resources.order.UpdateOrderTransaction;
import com.mercadopago.serialization.Serializer;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.apache.http.HttpResponse;
import org.apache.http.client.methods.HttpRequestBase;
import org.apache.http.protocol.HttpContext;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.Mockito;



class OrderClientTest extends BaseClientTest {

  @BeforeEach
  void resetTransportMock() {
    // This shared mock must not retain invocations or stubs from earlier tests.
    Mockito.reset(HTTP_CLIENT);
  }

  private static final String CREATE_ORDER_RESPONSE_FILE = "order/create_order_response.json";
  private static final String CREATE_TRANSACTION_RESPONSE_FILE =
      "order/create_transaction_response.json";
  private static final String UPDATE_TRANSACTION_FILE = "order/update_transaction_response.json";
  private static final String CAPTURE_ORDER_RESPONSE_FILE = "order/capture_order_response.json";
  private static final String CREATE_REFUND_TOTAL_RESPONSE_FILE =
      "order/create_refund_total_response.json";
  private static final String CREATE_REFUND_PARTIAL_RESPONSE_FILE =
      "order/create_refund_partial_response.json";
  private static final String ORDER_SEARCH_RESPONSE_FILE = "order/order_search_response.json";

    private final OrderClient client = new OrderClient();

    @Test
    void createSuccess() throws MPException, MPApiException, IOException {
        // given
        OrderCreateRequest request = getMinimumOrderCreateRequest();

        // Mock HttpClient
        HttpResponse response = MockHelper.generateHttpResponseFromFile(CREATE_ORDER_RESPONSE_FILE, HttpStatus.CREATED);
        Mockito.doReturn(response).when(HTTP_CLIENT).execute(any(HttpRequestBase.class), any(HttpContext.class));

        // when
        Order order = client.create(request);

        // then
        Assertions.assertNotNull(order);
        Assertions.assertEquals(request.getTotalAmount(), order.getTotalAmount());
    }

    @Test
    void createSplitOneToManySuccess() throws Exception {
        OrderCreateRequest request = OrderCreateRequest.builder()
                .type("online")
                .totalAmount("500.00")
                .externalReference("ext_ref_1234")
                .payer(OrderPayerRequest.builder().email("payer@example.com").build())
                .transactions(OrderTransactionRequest.builder()
                        .payments(Collections.singletonList(OrderPaymentRequest.builder()
                                .amount("500.00")
                                .paymentMethod(OrderPaymentMethodRequest.builder()
                                        .id("visa")
                                        .type("credit_card")
                                        .token("card_token")
                                        .installments(1)
                                        .build())
                                .build()))
                        .build())
                .splits(Arrays.asList(
                        OrderSplitRequest.builder()
                                .receiverId("3085796294")
                                .receiverType("owner")
                                .amount("250.00")
                                .description("Primary receiver")
                                .build(),
                        OrderSplitRequest.builder()
                                .receiverId("f54e4c2e-4edb-4ceb-9a81-c3e663232dda")
                                .receiverType("partner")
                                .amount("250.00")
                                .description("Secondary receiver")
                                .build()))
                .config(OrderConfigRequest.builder()
                        .splitRules(OrderSplitRulesRequest.builder().amountType("fixed").build())
                        .location(OrderLocationRequest.builder().stateId("BR-SP").build())
                        .build())
                .build();

        HttpResponse response = MockHelper.generateHttpResponseFromFile(
                CREATE_ORDER_RESPONSE_FILE, HttpStatus.CREATED);
        Mockito.doReturn(response).when(HTTP_CLIENT)
                .execute(any(HttpRequestBase.class), any(HttpContext.class));

        org.apache.http.message.BasicHttpResponse splitResponse =
                new org.apache.http.message.BasicHttpResponse(
                        new org.apache.http.ProtocolVersion("HTTP", 1, 1),
                        HttpStatus.CREATED, "Created");
        splitResponse.setEntity(new org.apache.http.entity.StringEntity(
                "{\"id\":\"ORD-SPLIT-1N\",\"type\":\"online\",\"total_amount\":\"500.00\"}",
                "UTF-8"));
        Mockito.doReturn(splitResponse).when(HTTP_CLIENT)
                .execute(any(HttpRequestBase.class), any(HttpContext.class));

        Order order = client.create(request, buildRequestOptions());

        Assertions.assertNotNull(order);
        Assertions.assertEquals(HttpStatus.CREATED, order.getResponse().getStatusCode());
        Assertions.assertEquals("500.00", order.getTotalAmount());
        Assertions.assertEquals("ORD-SPLIT-1N", order.getId());
        Assertions.assertEquals("online", order.getType());
        org.mockito.ArgumentCaptor<HttpRequestBase> sent =
                org.mockito.ArgumentCaptor.forClass(HttpRequestBase.class);
        Mockito.verify(HTTP_CLIENT).execute(sent.capture(), any(HttpContext.class));
        HttpRequestBase httpRequest = sent.getValue();
        Assertions.assertEquals("POST", httpRequest.getMethod());
        Assertions.assertEquals("/v1/orders", httpRequest.getURI().getPath());
        Assertions.assertNotNull(httpRequest.getFirstHeader("Authorization"));
        Assertions.assertNotNull(httpRequest.getFirstHeader("Content-Type"));
        Assertions.assertNotNull(httpRequest.getFirstHeader("X-Idempotency-Key"));
        com.google.gson.JsonObject body = com.google.gson.JsonParser.parseString(
                org.apache.http.util.EntityUtils.toString(
                        ((org.apache.http.HttpEntityEnclosingRequest) httpRequest).getEntity()))
                .getAsJsonObject();
        Assertions.assertEquals("500.00", body.get("total_amount").getAsString());
        Assertions.assertEquals(2, body.getAsJsonArray("splits").size());
        JsonObject owner = body.getAsJsonArray("splits").get(0).getAsJsonObject();
        Assertions.assertEquals("3085796294", owner.get("receiver_id").getAsString());
        Assertions.assertTrue(owner.get("receiver_id").getAsJsonPrimitive().isString());
        Assertions.assertEquals("owner", owner.get("receiver_type").getAsString());
        Assertions.assertEquals("250.00", owner.get("amount").getAsString());
        Assertions.assertTrue(owner.get("amount").getAsJsonPrimitive().isString());
        Assertions.assertEquals("Primary receiver", owner.get("description").getAsString());
        JsonObject partner = body.getAsJsonArray("splits").get(1).getAsJsonObject();
        Assertions.assertEquals("f54e4c2e-4edb-4ceb-9a81-c3e663232dda",
                partner.get("receiver_id").getAsString());
        Assertions.assertEquals("partner", partner.get("receiver_type").getAsString());
        Assertions.assertEquals("250.00", partner.get("amount").getAsString());
        Assertions.assertEquals("Secondary receiver", partner.get("description").getAsString());
        JsonObject config = body.getAsJsonObject("config");
        Assertions.assertEquals("fixed", config.getAsJsonObject("split_rules")
                .get("amount_type").getAsString());
        Assertions.assertEquals("BR-SP", config.getAsJsonObject("location")
                .get("state_id").getAsString());
    }

    private static OrderCreateRequest getMinimumOrderCreateRequest() {
        OrderPaymentRequest payment = OrderPaymentRequest.builder()
                .amount("10.00")
                .paymentMethod(OrderPaymentMethodRequest.builder()
                        .id("master")
                        .type("credit_card")
                        .token("card_token")
                        .installments(1)
                        .build())
                .build();

        List<OrderPaymentRequest> payments = new ArrayList<>();
        payments.add(payment);

        return OrderCreateRequest.builder()
                .type("online")
                .totalAmount("10.00")
                .externalReference("ext_ref")
                .payer(OrderPayerRequest.builder().email("test@email.com").build())
                .transactions(OrderTransactionRequest.builder()
                        .payments(payments)
                        .build())
                .build();
    }

    @Test
    void getSuccess() throws MPException, MPApiException, IOException {
        HttpResponse response = MockHelper.generateHttpResponseFromFile(CREATE_ORDER_RESPONSE_FILE, HttpStatus.OK);
        Mockito.doReturn(response).when(HTTP_CLIENT).execute(any(HttpRequestBase.class), any(HttpContext.class));

        String orderId = "123";
        Order order = client.get(orderId);

        Assertions.assertNotNull(order);
        Assertions.assertEquals(orderId, order.getId());
    }

    @Test
    void processSuccess() throws MPException, MPApiException, IOException {
        HttpResponse response = MockHelper.generateHttpResponseFromFile(CREATE_ORDER_RESPONSE_FILE, HttpStatus.OK);
        Mockito.doReturn(response).when(HTTP_CLIENT).execute(any(HttpRequestBase.class), any(HttpContext.class));

        String orderId = "123";
        Order order = client.process(orderId);

        Assertions.assertNotNull(order);
        Assertions.assertEquals(orderId, order.getId());
    }

    @Test
    void processWithNullIdThrowsException() {
        String orderId = null;

        IllegalArgumentException exception = Assertions.assertThrows(IllegalArgumentException.class, () -> {
            client.process(orderId);
        });

        Assertions.assertEquals("Order id cannot be null or empty", exception.getMessage());
    }

    @Test
    void processWithEmptyIdThrowsException() {
        String orderId = "";

        IllegalArgumentException exception = Assertions.assertThrows(IllegalArgumentException.class, () -> {
            client.process(orderId);
        });

        Assertions.assertEquals("Order id cannot be null or empty", exception.getMessage());
    }

    @Test
    void createTransactionWithRequestOptionsSuccess() throws MPException, MPApiException, IOException {
        HttpResponse response = MockHelper.generateHttpResponseFromFile(CREATE_TRANSACTION_RESPONSE_FILE,
                HttpStatus.OK);

        Mockito.doReturn(response).when(HTTP_CLIENT).execute(any(HttpRequestBase.class), any(HttpContext.class));

        String orderId = "123";
        OrderPaymentRequest paymentRequest = OrderPaymentRequest.builder()
                .amount("100.00")
                .paymentMethod(OrderPaymentMethodRequest.builder()
                        .id("master")
                        .type("credit_card")
                        .token("some-token")
                        .installments(1)
                        .statementDescriptor("statement")
                        .build())
                .build();

        OrderTransactionRequest request = OrderTransactionRequest.builder()
                .payments(Collections.singletonList(paymentRequest))
                .build();

        OrderTransaction orderTransaction = client.createTransaction(orderId, request);

        Assertions.assertNotNull(orderTransaction);
        Assertions.assertEquals("100.00", orderTransaction.getPayments().get(0).getAmount());
        Assertions.assertEquals("master", orderTransaction.getPayments().get(0).getPaymentMethod().getId());
    }

    @Test
    void deleteTransactionSuccessWithValidIds() throws MPException, MPApiException, IOException {
        HttpResponse response = MockHelper.generateHttpResponse(HttpStatus.NO_CONTENT);
        Mockito.doReturn(response).when(HTTP_CLIENT).execute(any(HttpRequestBase.class), any(HttpContext.class));

        String orderId = "123";
        String transactionId = "pay_01JC44RS4MZE4Z7KJVCDP249FR";

        OrderTransaction result = client.deleteTransaction(orderId, transactionId);

        Assertions.assertNotNull(result);
        Assertions.assertNotNull(result.getResponse());
        Assertions.assertEquals(HttpStatus.NO_CONTENT, result.getResponse().getStatusCode());
    }

    @Test
    void updateTransactionSuccessWithValidIds() throws MPException, MPApiException, IOException {
        HttpResponse response = MockHelper.generateHttpResponseFromFile(UPDATE_TRANSACTION_FILE, HttpStatus.OK);
        Mockito.doReturn(response).when(HTTP_CLIENT).execute(any(HttpRequestBase.class), any(HttpContext.class));

        String orderId = "123";
        String transactionId = "pay_01JC44RS4MZE4Z7KJVCDP249FR";

        OrderPaymentRequest paymentRequest = OrderPaymentRequest.builder()
                .paymentMethod(OrderPaymentMethodRequest.builder().installments(3).build())
                .build();

        UpdateOrderTransaction updatedTransaction = client.updateTransaction(orderId, transactionId, paymentRequest);

        Assertions.assertNotNull(updatedTransaction);
        Assertions.assertEquals(HttpStatus.OK, updatedTransaction.getResponse().getStatusCode());
    }

    @Test
    void captureSuccess() throws MPException, MPApiException, IOException {

        // Mock HttpClient
        HttpResponse response = MockHelper.generateHttpResponseFromFile(CAPTURE_ORDER_RESPONSE_FILE, HttpStatus.OK);
        Mockito.doReturn(response).when(HTTP_CLIENT).execute(any(HttpRequestBase.class), any(HttpContext.class));

        // when
        Order order = client.capture("123");

        // then
        Assertions.assertNotNull(order);
        Assertions.assertEquals(order.getStatus(), "processed");
    }

    @Test
    void refundTotalSuccess() throws MPException, MPApiException, IOException {
        HttpResponse response = MockHelper.generateHttpResponseFromFile(CREATE_REFUND_TOTAL_RESPONSE_FILE,
                HttpStatus.OK);
        Mockito.doReturn(response).when(HTTP_CLIENT).execute(any(HttpRequestBase.class), any(HttpContext.class));

        String id = "123";

        Order orderRefund = client.refund(id);

        Assertions.assertNotNull(orderRefund);
        Assertions.assertEquals(HttpStatus.OK, orderRefund.getResponse().getStatusCode());
        Assertions.assertNotNull(orderRefund.getResponse());
        Assertions.assertEquals("refunded", orderRefund.getStatus());
    }

    @Test
    void refundPartialSuccess() throws MPException, MPApiException, IOException {
        HttpResponse response = MockHelper.generateHttpResponseFromFile(CREATE_REFUND_PARTIAL_RESPONSE_FILE,
                HttpStatus.OK);
        Mockito.doReturn(response).when(HTTP_CLIENT).execute(any(HttpRequestBase.class), any(HttpContext.class));

        String orderId = "123";

        OrderRefundPaymentRequest paymentRequest = OrderRefundPaymentRequest.builder()
                .id("pay_01JCK2RRKV10XVTEBJR598QH9Z")
                .amount("50.00")
                .build();

        OrderRefundRequest refundRequest = OrderRefundRequest.builder()
                .transactions(Collections.singletonList(paymentRequest))
                .build();

        JsonObject payload = Serializer.serializeToJson(refundRequest);
        Order orderRefund = client.refund(orderId, refundRequest);

        Assertions.assertNotNull(payload);
        Assertions.assertTrue(payload.has("transactions"));
        Assertions.assertEquals("50.00",
                payload.getAsJsonArray("transactions").get(0).getAsJsonObject().get("amount").getAsString());
        Assertions.assertNotNull(orderRefund);
        Assertions.assertEquals(HttpStatus.OK, orderRefund.getResponse().getStatusCode());
    }

    @Test
    void refundWithValidRequestPayload() throws IOException {
        HttpResponse response = MockHelper.generateHttpResponseFromFile(CREATE_REFUND_TOTAL_RESPONSE_FILE,
                HttpStatus.OK);
        Mockito.doReturn(response).when(HTTP_CLIENT).execute(any(HttpRequestBase.class), any(HttpContext.class));

        OrderRefundRequest refundRequest = OrderRefundRequest.builder()
                .transactions(Collections.singletonList(OrderRefundPaymentRequest.builder()
                        .id("pay_01JCK2RRKV10XVTEBJR598QH9Z")
                        .amount("50.00")
                        .build()))
                .build();

        JsonObject payload = Serializer.serializeToJson(refundRequest);
        Assertions.assertNotNull(payload);
        Assertions.assertTrue(payload.has("transactions"));
        Assertions.assertEquals("50.00",
                payload.getAsJsonArray("transactions").get(0).getAsJsonObject().get("amount").getAsString());
    }

    @Test
    void validOrderIDWithValidId() {
        String validId = "123";
        Assertions.assertDoesNotThrow(() -> {
            client.validateOrderID(validId);
        });
    }

    @Test
    void validOrderIDWithNullIdThrowsException() {
        String nullId = null;
        IllegalArgumentException exception = Assertions.assertThrows(IllegalArgumentException.class, () -> {
            client.validateOrderID(nullId);
        });
        Assertions.assertEquals("Order id cannot be null or empty", exception.getMessage());
    }

    @Test
    void validOrderIDWithEmptyIdThrowsException() {
        String emptyId = "";
        IllegalArgumentException exception = Assertions.assertThrows(IllegalArgumentException.class, () -> {
            client.validateOrderID(emptyId);
        });
        Assertions.assertEquals("Order id cannot be null or empty", exception.getMessage());
    }

    @Test
    void validTransactionIDWithValidId() {
        String validId = "trans_123";
        Assertions.assertDoesNotThrow(() -> {
            client.validateTransactionID(validId);
        });
    }

    @Test
    void validTransactionIDWithNullIdThrowsException() {
        IllegalArgumentException exception = Assertions.assertThrows(IllegalArgumentException.class, () -> {
            client.validateTransactionID(null);
        });
        Assertions.assertEquals("Transaction id cannot be null or empty", exception.getMessage());
    }

    @Test
    void validTransactionIDWithEmptyIdThrowsException() {
        String emptyId = "";
        IllegalArgumentException exception = Assertions.assertThrows(IllegalArgumentException.class, () -> {
            client.validateTransactionID(emptyId);
        });
        Assertions.assertEquals("Transaction id cannot be null or empty", exception.getMessage());
    }


    @Test
    void captureModeIsAutomaticAsync() throws Exception {
        OrderCreateRequest request = OrderCreateRequest.builder()
                .type("online")
                .totalAmount("100.00")
                .externalReference("ext_ref")
                .captureMode("automatic_async")
                .payer(OrderPayerRequest.builder().email("test@email.com").build())
                .transactions(OrderTransactionRequest.builder().build())
                .build();

        HttpResponse response = MockHelper.generateHttpResponseFromFile(CREATE_ORDER_RESPONSE_FILE, HttpStatus.CREATED);
        Mockito.doReturn(response).when(HTTP_CLIENT).execute(any(HttpRequestBase.class), any(HttpContext.class));

        Order order = client.create(request);

        Assertions.assertNotNull(order);

        JsonObject payload = com.mercadopago.serialization.Serializer.serializeToJson(request);
        Assertions.assertEquals("automatic_async", payload.get("capture_mode").getAsString());
    }

    @Test
    void captureModeIsManual() throws Exception {
        OrderCreateRequest request = OrderCreateRequest.builder()
                .type("online")
                .totalAmount("100.00")
                .externalReference("ext_ref")
                .captureMode("manual")
                .payer(OrderPayerRequest.builder().email("test@email.com").build())
                .transactions(OrderTransactionRequest.builder().build())
                .build();

        HttpResponse response = MockHelper.generateHttpResponseFromFile(CREATE_ORDER_RESPONSE_FILE, HttpStatus.CREATED);
        Mockito.doReturn(response).when(HTTP_CLIENT).execute(any(HttpRequestBase.class), any(HttpContext.class));

        Order order = client.create(request);
        Assertions.assertNotNull(order);

        JsonObject payload = com.mercadopago.serialization.Serializer.serializeToJson(request);
        Assertions.assertEquals("manual", payload.get("capture_mode").getAsString());
    }

    @Test
    void orderHasAdditionalInfo() throws Exception {
        AdditionalInfoRequest additionalInfo = AdditionalInfoRequest.builder()
                .payer(PayerInfo.builder()
                        .authenticationType("MFA")
                        .registrationDate("2025-09-15")
                        .isPrimeUser(true)
                        .build())
                .platform(PlatformInfo.builder()
                        .seller(SellerInfo.builder()
                                .email("loja@email.com")
                                .address(SellerAddress.builder().country("BR").build())
                                .build())
                        .build())
                .build();

        OrderCreateRequest request = OrderCreateRequest.builder()
                .type("online")
                .totalAmount("100.00")
                .externalReference("ext_ref")
                .additionalInfo(additionalInfo)
                .payer(OrderPayerRequest.builder().email("test@email.com").build())
                .transactions(OrderTransactionRequest.builder().build())
                .build();


        HttpResponse response = MockHelper.generateHttpResponseFromFile(CREATE_ORDER_RESPONSE_FILE, HttpStatus.CREATED);
        Mockito.doReturn(response).when(HTTP_CLIENT).execute(any(HttpRequestBase.class), any(HttpContext.class));

        Order order = client.create(request);

        Assertions.assertNotNull(order);
        JsonObject additionalInfoJson = com.mercadopago.serialization.Serializer
                .serializeToJson(request)
                .getAsJsonObject("additional_info");
        Assertions.assertNotNull(additionalInfoJson);

        Assertions.assertEquals(
                "MFA",
                additionalInfoJson.getAsJsonObject("payer").get("authentication_type").getAsString());
        Assertions.assertEquals(
                "2025-09-15",
                additionalInfoJson.getAsJsonObject("payer").get("registration_date").getAsString());
        Assertions.assertTrue(
                additionalInfoJson.getAsJsonObject("payer").get("is_prime_user").getAsBoolean());

        Assertions.assertEquals(
                "loja@email.com",
                additionalInfoJson.getAsJsonObject("platform").getAsJsonObject("seller").get("email").getAsString());
        Assertions.assertEquals(
                "BR",
                additionalInfoJson.getAsJsonObject("platform").getAsJsonObject("seller")
                        .getAsJsonObject("address").get("country").getAsString());
    }

    @Test
    void orderHasPaymentMethodIdBolbradesco() throws Exception {
        OrderPaymentMethodRequest paymentMethod = OrderPaymentMethodRequest.builder()
                .type("ticket")
                .id("bolbradesco")
                .build();

        OrderPaymentRequest payment = OrderPaymentRequest.builder()
                .amount("84.00")
                .paymentMethod(paymentMethod)
                .build();

        OrderCreateRequest request = OrderCreateRequest.builder()
                .type("ticket")
                .totalAmount("84.00")
                .transactions(OrderTransactionRequest.builder().payments(Arrays.asList(payment)).build())
                .payer(OrderPayerRequest.builder().email("test@email.com").build())
                .build();

        HttpResponse response = MockHelper.generateHttpResponseFromFile(CREATE_ORDER_RESPONSE_FILE, HttpStatus.CREATED);
        Mockito.doReturn(response).when(HTTP_CLIENT).execute(any(HttpRequestBase.class), any(HttpContext.class));

        Order order = client.create(request);
        Assertions.assertNotNull(order);

        JsonObject paymentMethodJson = com.mercadopago.serialization.Serializer
                .serializeToJson(request)
                .getAsJsonObject("transactions")
                .getAsJsonArray("payments")
                .get(0).getAsJsonObject()
                .getAsJsonObject("payment_method");
        Assertions.assertNotNull(paymentMethodJson);

        Assertions.assertEquals("ticket", paymentMethodJson.get("type").getAsString());
        Assertions.assertEquals("bolbradesco", paymentMethodJson.get("id").getAsString());
    }


    @Test
    void orderHasPaymentMethodIdBoleto() throws Exception {
        OrderPaymentMethodRequest paymentMethod = OrderPaymentMethodRequest.builder()
                .type("ticket")
                .id("boleto")
                .build();

        OrderPaymentRequest payment = OrderPaymentRequest.builder()
                .amount("84.00")
                .paymentMethod(paymentMethod)
                .build();

        OrderCreateRequest request = OrderCreateRequest.builder()
                .type("ticket")
                .totalAmount("84.00")
                .transactions(OrderTransactionRequest.builder().payments(Arrays.asList(payment)).build())
                .payer(OrderPayerRequest.builder().email("test@email.com").build())
                .build();

        HttpResponse response = MockHelper.generateHttpResponseFromFile(CREATE_ORDER_RESPONSE_FILE, HttpStatus.CREATED);
        Mockito.doReturn(response).when(HTTP_CLIENT).execute(any(HttpRequestBase.class), any(HttpContext.class));

        Order order = client.create(request);
        Assertions.assertNotNull(order);

        JsonObject paymentMethodJson = com.mercadopago.serialization.Serializer
                .serializeToJson(request)
                .getAsJsonObject("transactions")
                .getAsJsonArray("payments")
                .get(0).getAsJsonObject()
                .getAsJsonObject("payment_method");
        Assertions.assertNotNull(paymentMethodJson);

        Assertions.assertEquals("ticket", paymentMethodJson.get("type").getAsString());
        Assertions.assertEquals("boleto", paymentMethodJson.get("id").getAsString());
    }

    @Test
    void orderPixPaymentMethodDoesNotIncludeInstallments() throws Exception {
        OrderPaymentMethodRequest paymentMethod = OrderPaymentMethodRequest.builder()
                .type("bank_transfer")
                .id("pix")
                .build();

        OrderPaymentRequest payment = OrderPaymentRequest.builder()
                .amount("10.50")
                .paymentMethod(paymentMethod)
                .build();

        OrderCreateRequest request = OrderCreateRequest.builder()
                .type("online")
                .totalAmount("10.50")
                .transactions(OrderTransactionRequest.builder().payments(Arrays.asList(payment)).build())
                .payer(OrderPayerRequest.builder().email("test@email.com").build())
                .build();

        JsonObject paymentMethodJson = Serializer
                .serializeToJson(request)
                .getAsJsonObject("transactions")
                .getAsJsonArray("payments")
                .get(0).getAsJsonObject()
                .getAsJsonObject("payment_method");

        Assertions.assertEquals("bank_transfer", paymentMethodJson.get("type").getAsString());
        Assertions.assertEquals("pix", paymentMethodJson.get("id").getAsString());
        Assertions.assertFalse(paymentMethodJson.has("installments"),
                "installments must not be present in the JSON for bank_transfer payment methods");
    }

  @Test
  void searchSuccess() throws MPException, MPApiException, IOException {
    HttpResponse httpResponse =
        generateHttpResponseFromFile(ORDER_SEARCH_RESPONSE_FILE, HttpStatus.OK);
    Mockito.doReturn(httpResponse)
        .when(HTTP_CLIENT)
        .execute(any(HttpRequestBase.class), any(HttpContext.class));

    MPSearchRequest request = MPSearchRequest.builder().limit(5).offset(0).build();
    OrderSearchResponse result = client.search(request);

    Assertions.assertEquals(HttpStatus.OK, result.getResponse().getStatusCode());
    Assertions.assertEquals(10, result.getPaging().getTotal());
    Assertions.assertEquals(2, result.getPaging().getTotalPages());
    Assertions.assertEquals(5, result.getPaging().getLimit());
    Assertions.assertEquals(0, result.getPaging().getOffset());
    Assertions.assertEquals(1, result.getData().size());
    Assertions.assertEquals("123", result.getData().get(0).getId());
  }

  @Test
  void searchWithRequestOptionsSuccess() throws MPException, MPApiException, IOException {
    HttpResponse httpResponse =
        generateHttpResponseFromFile(ORDER_SEARCH_RESPONSE_FILE, HttpStatus.OK);
    Mockito.doReturn(httpResponse)
        .when(HTTP_CLIENT)
        .execute(any(HttpRequestBase.class), any(HttpContext.class));

    MPSearchRequest request = MPSearchRequest.builder().limit(5).offset(0).build();
    OrderSearchResponse result = client.search(request, buildRequestOptions());

    Assertions.assertEquals(HttpStatus.OK, result.getResponse().getStatusCode());
    Assertions.assertEquals(10, result.getPaging().getTotal());
    Assertions.assertEquals(1, result.getData().size());
  }

  @Test
  void cancelSuccess() throws MPException, MPApiException, IOException {
    HttpResponse httpResponse =
        generateHttpResponseFromFile(CREATE_ORDER_RESPONSE_FILE, HttpStatus.OK);
    Mockito.doReturn(httpResponse)
        .when(HTTP_CLIENT)
        .execute(any(HttpRequestBase.class), any(HttpContext.class));

    Order result = client.cancel("123");

    Assertions.assertNotNull(result);
    Assertions.assertEquals(HttpStatus.OK, result.getResponse().getStatusCode());
    Assertions.assertEquals("123", result.getId());
  }

  @Test
  void cancelWithRequestOptionsSuccess() throws MPException, MPApiException, IOException {
    HttpResponse httpResponse =
        generateHttpResponseFromFile(CREATE_ORDER_RESPONSE_FILE, HttpStatus.OK);
    Mockito.doReturn(httpResponse)
        .when(HTTP_CLIENT)
        .execute(any(HttpRequestBase.class), any(HttpContext.class));

    Order result = client.cancel("123", buildRequestOptions());

    Assertions.assertNotNull(result);
    Assertions.assertEquals(HttpStatus.OK, result.getResponse().getStatusCode());
  }

  @Test
  void refundSplitOneToManyCreated() throws Exception {
    String responseJson = "{\"id\":\"ORD_SPLIT_1N\",\"status\":\"refunded\","
        + "\"status_detail\":\"refunded\",\"transactions\":{\"refunds\":[{"
        + "\"id\":\"REF_SPLIT_1N\",\"amount\":\"250.00\",\"status\":\"processed\"}]}}";
    org.apache.http.message.BasicHttpResponse response =
        new org.apache.http.message.BasicHttpResponse(
            new org.apache.http.ProtocolVersion("HTTP", 1, 1), HttpStatus.CREATED, "Created");
    response.setEntity(new org.apache.http.entity.StringEntity(responseJson, "UTF-8"));
    Mockito.doReturn(response).when(HTTP_CLIENT)
        .execute(any(HttpRequestBase.class), any(HttpContext.class));

    OrderRefundRequest request = OrderRefundRequest.builder()
        .receiverSplits(Collections.singletonList(OrderSplitRefundRequest.builder()
            .receiverId("550e8400-e29b-41d4-a716-446655440001")
            .amount("250.00")
            .build()))
        .build();
    Order order = client.refund("ORD_SPLIT_1N", request, buildRequestOptions());

    Assertions.assertEquals(HttpStatus.CREATED, order.getResponse().getStatusCode());
    Assertions.assertEquals("ORD_SPLIT_1N", order.getId());
    Assertions.assertEquals("refunded", order.getStatus());
    Assertions.assertEquals("refunded", order.getStatusDetail());
    Assertions.assertNotNull(order.getTransactions());
    org.mockito.ArgumentCaptor<HttpRequestBase> sent =
        org.mockito.ArgumentCaptor.forClass(HttpRequestBase.class);
    Mockito.verify(HTTP_CLIENT).execute(sent.capture(), any(HttpContext.class));
    HttpRequestBase httpRequest = sent.getValue();
    Assertions.assertEquals("POST", httpRequest.getMethod());
    Assertions.assertEquals("/v1/orders/ORD_SPLIT_1N/refund", httpRequest.getURI().getPath());
    Assertions.assertNotNull(httpRequest.getFirstHeader("Authorization"));
    Assertions.assertNotNull(httpRequest.getFirstHeader("Content-Type"));
    Assertions.assertNotNull(httpRequest.getFirstHeader("X-Idempotency-Key"));
    JsonObject body = com.google.gson.JsonParser.parseString(
        org.apache.http.util.EntityUtils.toString(
            ((org.apache.http.HttpEntityEnclosingRequest) httpRequest).getEntity()))
        .getAsJsonObject();
    Assertions.assertFalse(body.has("transactions"));
    Assertions.assertEquals(1, body.getAsJsonArray("splits").size());
    JsonObject split = body.getAsJsonArray("splits").get(0).getAsJsonObject();
    Assertions.assertEquals(2, split.size());
    Assertions.assertTrue(split.get("receiver_id").getAsJsonPrimitive().isString());
    Assertions.assertEquals("550e8400-e29b-41d4-a716-446655440001",
        split.get("receiver_id").getAsString());
    Assertions.assertTrue(split.get("amount").getAsJsonPrimitive().isString());
    Assertions.assertEquals("250.00", split.get("amount").getAsString());
  }

  @Test
  void refundCheckoutProSplitCreated() throws Exception {
    String responseJson = "{\"id\":\"ORD_CHECKOUT_PRO\",\"status\":\"processed\","
        + "\"status_detail\":\"partially_refunded\",\"transactions\":{\"refunds\":[{"
        + "\"id\":\"REF_CHECKOUT_PRO\",\"amount\":\"50.00\",\"status\":\"processed\"}]}}";
    org.apache.http.message.BasicHttpResponse response =
        new org.apache.http.message.BasicHttpResponse(
            new org.apache.http.ProtocolVersion("HTTP", 1, 1), HttpStatus.CREATED, "Created");
    response.setEntity(new org.apache.http.entity.StringEntity(responseJson, "UTF-8"));
    Mockito.doReturn(response).when(HTTP_CLIENT)
        .execute(any(HttpRequestBase.class), any(HttpContext.class));

    OrderRefundRequest request = OrderRefundRequest.builder()
        .userSplits(Collections.singletonList(OrderUserSplitRefundRequest.builder()
            .userId(1L)
            .amount("50.00")
            .build()))
        .build();
    Order order = client.refund("ORD_CHECKOUT_PRO", request, buildRequestOptions());

    Assertions.assertEquals(HttpStatus.CREATED, order.getResponse().getStatusCode());
    Assertions.assertEquals("ORD_CHECKOUT_PRO", order.getId());
    Assertions.assertEquals("processed", order.getStatus());
    Assertions.assertEquals("partially_refunded", order.getStatusDetail());
    Assertions.assertNotNull(order.getTransactions());
    org.mockito.ArgumentCaptor<HttpRequestBase> sent =
        org.mockito.ArgumentCaptor.forClass(HttpRequestBase.class);
    Mockito.verify(HTTP_CLIENT).execute(sent.capture(), any(HttpContext.class));
    HttpRequestBase httpRequest = sent.getValue();
    Assertions.assertEquals("POST", httpRequest.getMethod());
    Assertions.assertEquals("/v1/orders/ORD_CHECKOUT_PRO/refund", httpRequest.getURI().getPath());
    Assertions.assertNotNull(httpRequest.getFirstHeader("Authorization"));
    Assertions.assertNotNull(httpRequest.getFirstHeader("Content-Type"));
    Assertions.assertNotNull(httpRequest.getFirstHeader("X-Idempotency-Key"));
    JsonObject body = com.google.gson.JsonParser.parseString(
        org.apache.http.util.EntityUtils.toString(
            ((org.apache.http.HttpEntityEnclosingRequest) httpRequest).getEntity()))
        .getAsJsonObject();
    Assertions.assertFalse(body.has("transactions"));
    Assertions.assertEquals(1, body.getAsJsonArray("splits").size());
    JsonObject split = body.getAsJsonArray("splits").get(0).getAsJsonObject();
    Assertions.assertEquals(2, split.size());
    Assertions.assertTrue(split.get("user_id").getAsJsonPrimitive().isNumber());
    Assertions.assertEquals(1L, split.get("user_id").getAsLong());
    Assertions.assertTrue(split.get("amount").getAsJsonPrimitive().isString());
    Assertions.assertEquals("50.00", split.get("amount").getAsString());
  }

  @Test
  void qrCreateSendsDiscountsAndReturnsTypedQrResponse() throws Exception {
    OrderCreateRequest request = OrderCreateRequest.builder()
        .type("qr")
        .externalReference("QR-REF-1")
        .totalAmount("100.00")
        .config(OrderConfigRequest.builder()
            .qr(OrderQrConfigRequest.builder().externalPosId("POS-QR").mode("hybrid").build())
            .build())
        .discounts(OrderDiscountsRequest.builder()
            .paymentMethods(Collections.singletonList(OrderDiscountPaymentMethodRequest.builder()
                .type("account_money").newTotalAmount("90.00").build()))
            .build())
        .transactions(OrderTransactionRequest.builder()
            .payments(Collections.singletonList(OrderPaymentRequest.builder().amount("100.00").build()))
            .build())
        .build();
    String json = "{\"id\":\"QR-1\",\"type\":\"qr\",\"status\":\"created\","
        + "\"config\":{\"qr\":{\"external_pos_id\":\"POS-QR\",\"mode\":\"hybrid\"}},"
        + "\"discounts\":{\"payment_methods\":[{\"type\":\"account_money\","
        + "\"new_total_amount\":\"90.00\"}]},\"type_response\":{\"qr_data\":\"QR-PAYLOAD\"}}";
    org.apache.http.message.BasicHttpResponse response =
        new org.apache.http.message.BasicHttpResponse(
            new org.apache.http.ProtocolVersion("HTTP", 1, 1), HttpStatus.CREATED, "Created");
    response.setEntity(new org.apache.http.entity.StringEntity(json, "UTF-8"));
    Mockito.doReturn(response).when(HTTP_CLIENT)
        .execute(any(HttpRequestBase.class), any(HttpContext.class));

    Order result = client.create(request, buildRequestOptions());

    Assertions.assertEquals(HttpStatus.CREATED, result.getResponse().getStatusCode());
    Assertions.assertEquals("QR-1", result.getId());
    Assertions.assertEquals("qr", result.getType());
    Assertions.assertEquals("POS-QR", result.getConfig().getQr().getExternalPosId());
    Assertions.assertEquals("hybrid", result.getConfig().getQr().getMode());
    Assertions.assertEquals("QR-PAYLOAD", result.getTypeResponse().getQrData());
    Assertions.assertEquals("90.00", result.getDiscounts().getPaymentMethods().get(0)
        .getNewTotalAmount());
    org.mockito.ArgumentCaptor<HttpRequestBase> sent =
        org.mockito.ArgumentCaptor.forClass(HttpRequestBase.class);
    Mockito.verify(HTTP_CLIENT).execute(sent.capture(), any(HttpContext.class));
    HttpRequestBase httpRequest = sent.getValue();
    Assertions.assertEquals("POST", httpRequest.getMethod());
    Assertions.assertEquals("/v1/orders", httpRequest.getURI().getPath());
    Assertions.assertNotNull(httpRequest.getFirstHeader("Authorization"));
    Assertions.assertNotNull(httpRequest.getFirstHeader("Content-Type"));
    Assertions.assertNotNull(httpRequest.getFirstHeader("X-Idempotency-Key"));
    JsonObject body = com.google.gson.JsonParser.parseString(
        org.apache.http.util.EntityUtils.toString(
            ((org.apache.http.HttpEntityEnclosingRequest) httpRequest).getEntity()))
        .getAsJsonObject();
    Assertions.assertEquals("qr", body.get("type").getAsString());
    Assertions.assertEquals("QR-REF-1", body.get("external_reference").getAsString());
    Assertions.assertEquals("POS-QR", body.getAsJsonObject("config").getAsJsonObject("qr")
        .get("external_pos_id").getAsString());
    Assertions.assertEquals("hybrid", body.getAsJsonObject("config").getAsJsonObject("qr")
        .get("mode").getAsString());
    JsonObject discount = body.getAsJsonObject("discounts")
        .getAsJsonArray("payment_methods").get(0).getAsJsonObject();
    Assertions.assertEquals("account_money", discount.get("type").getAsString());
    Assertions.assertTrue(discount.get("new_total_amount").getAsJsonPrimitive().isString());
    Assertions.assertEquals("90.00", discount.get("new_total_amount").getAsString());
    Assertions.assertFalse(body.getAsJsonObject("transactions").has("cash_outs"));
  }

  @Test
  void qrCaCreateReturnsTypedCashOutAndSendsQrConfig() throws Exception {
    OrderCreateRequest request = OrderCreateRequest.builder()
        .type("qr")
        .totalAmount("120.00")
        .config(OrderConfigRequest.builder()
            .qr(OrderQrConfigRequest.builder().externalPosId("POS-CA").mode("dynamic").build())
            .build())
        .transactions(OrderTransactionRequest.builder()
            .cashOuts(Collections.singletonList(OrderCashOutRequest.builder().amount("20.00").build()))
            .build())
        .build();
    String json = "{\"id\":\"QR-CA-1\",\"type\":\"qr\",\"config\":{\"qr\":{\"external_pos_id\":\"POS-CA\",\"mode\":\"dynamic\"}},\"transactions\":{\"cash_outs\":[{\"amount\":\"20.00\"}]}}";
    org.apache.http.message.BasicHttpResponse response =
        new org.apache.http.message.BasicHttpResponse(
            new org.apache.http.ProtocolVersion("HTTP", 1, 1), HttpStatus.CREATED, "Created");
    response.setEntity(new org.apache.http.entity.StringEntity(json, "UTF-8"));
    Mockito.doReturn(response).when(HTTP_CLIENT)
        .execute(any(HttpRequestBase.class), any(HttpContext.class));

    Order result = client.create(request, buildRequestOptions());

    Assertions.assertEquals("qr", result.getType());
    Assertions.assertEquals("dynamic", result.getConfig().getQr().getMode());
    Assertions.assertEquals("POS-CA", result.getConfig().getQr().getExternalPosId());
    Assertions.assertEquals("20.00", result.getTransactions().getCashOuts().get(0).getAmount());
    org.mockito.ArgumentCaptor<HttpRequestBase> sent =
        org.mockito.ArgumentCaptor.forClass(HttpRequestBase.class);
    Mockito.verify(HTTP_CLIENT).execute(sent.capture(), any(HttpContext.class));
    HttpRequestBase httpRequest = sent.getValue();
    Assertions.assertEquals("POST", httpRequest.getMethod());
    Assertions.assertEquals("/v1/orders", httpRequest.getURI().getPath());
    Assertions.assertNotNull(httpRequest.getFirstHeader("Authorization"));
    Assertions.assertNotNull(httpRequest.getFirstHeader("Content-Type"));
    Assertions.assertNotNull(httpRequest.getFirstHeader("X-Idempotency-Key"));
    JsonObject body = com.google.gson.JsonParser.parseString(
        org.apache.http.util.EntityUtils.toString(
            ((org.apache.http.HttpEntityEnclosingRequest) httpRequest).getEntity()))
        .getAsJsonObject();
    Assertions.assertEquals("qr", body.get("type").getAsString());
    Assertions.assertEquals("POS-CA", body.getAsJsonObject("config")
        .getAsJsonObject("qr").get("external_pos_id").getAsString());
    Assertions.assertEquals("dynamic", body.getAsJsonObject("config")
        .getAsJsonObject("qr").get("mode").getAsString());
    Assertions.assertTrue(body.getAsJsonObject("transactions").getAsJsonArray("cash_outs")
        .get(0).getAsJsonObject().get("amount").getAsJsonPrimitive().isString());
  }

  @Test
  void qrGetReturnsTypedSourceSpecificFields() throws Exception {
    String json = "{\"id\":\"QR-1\",\"type\":\"qr\",\"config\":{\"qr\":{\"external_pos_id\":\"POS-QR\",\"mode\":\"hybrid\"}},"
        + "\"discounts\":{\"payment_methods\":[{\"type\":\"account_money\",\"new_total_amount\":\"90.00\"}]},"
        + "\"type_response\":{\"qr_data\":\"QR-PAYLOAD\"}}";
    org.apache.http.message.BasicHttpResponse response =
        new org.apache.http.message.BasicHttpResponse(
            new org.apache.http.ProtocolVersion("HTTP", 1, 1), HttpStatus.OK, "OK");
    response.setEntity(new org.apache.http.entity.StringEntity(json, "UTF-8"));
    Mockito.doReturn(response).when(HTTP_CLIENT)
        .execute(any(HttpRequestBase.class), any(HttpContext.class));

    Order order = client.get("QR-1", buildRequestOptions());

    Assertions.assertEquals("qr", order.getType());
    Assertions.assertEquals("POS-QR", order.getConfig().getQr().getExternalPosId());
    Assertions.assertEquals("hybrid", order.getConfig().getQr().getMode());
    Assertions.assertEquals("90.00", order.getDiscounts().getPaymentMethods().get(0).getNewTotalAmount());
    Assertions.assertEquals("QR-PAYLOAD", order.getTypeResponse().getQrData());
    org.mockito.ArgumentCaptor<HttpRequestBase> sent =
        org.mockito.ArgumentCaptor.forClass(HttpRequestBase.class);
    Mockito.verify(HTTP_CLIENT).execute(sent.capture(), any(HttpContext.class));
    Assertions.assertEquals("GET", sent.getValue().getMethod());
    Assertions.assertEquals("/v1/orders/QR-1", sent.getValue().getURI().getPath());
    Assertions.assertNotNull(sent.getValue().getFirstHeader("Authorization"));
  }

  @Test
  void qrCaGetReturnsTypedCashOutAndUsesBodylessTransport() throws Exception {
    String json = "{\"id\":\"QR-CA-1\",\"type\":\"qr\","
        + "\"config\":{\"qr\":{\"external_pos_id\":\"POS-CA\",\"mode\":\"dynamic\"}},"
        + "\"transactions\":{\"cash_outs\":[{\"amount\":\"20.00\"}]}}";
    org.apache.http.message.BasicHttpResponse response =
        new org.apache.http.message.BasicHttpResponse(
            new org.apache.http.ProtocolVersion("HTTP", 1, 1), HttpStatus.OK, "OK");
    response.setEntity(new org.apache.http.entity.StringEntity(json, "UTF-8"));
    Mockito.doReturn(response).when(HTTP_CLIENT)
        .execute(any(HttpRequestBase.class), any(HttpContext.class));

    Order order = client.get("QR-CA-1", buildRequestOptions());

    Assertions.assertEquals(HttpStatus.OK, order.getResponse().getStatusCode());
    Assertions.assertEquals("QR-CA-1", order.getId());
    Assertions.assertEquals("qr", order.getType());
    Assertions.assertEquals("POS-CA", order.getConfig().getQr().getExternalPosId());
    Assertions.assertEquals("dynamic", order.getConfig().getQr().getMode());
    Assertions.assertEquals("20.00", order.getTransactions().getCashOuts().get(0).getAmount());
    org.mockito.ArgumentCaptor<HttpRequestBase> sent =
        org.mockito.ArgumentCaptor.forClass(HttpRequestBase.class);
    Mockito.verify(HTTP_CLIENT).execute(sent.capture(), any(HttpContext.class));
    Assertions.assertEquals("GET", sent.getValue().getMethod());
    Assertions.assertEquals("/v1/orders/QR-CA-1", sent.getValue().getURI().getPath());
    Assertions.assertNotNull(sent.getValue().getFirstHeader("Authorization"));
    Assertions.assertFalse(sent.getValue() instanceof org.apache.http.HttpEntityEnclosingRequest
        && ((org.apache.http.HttpEntityEnclosingRequest) sent.getValue()).getEntity() != null);
  }

  @Test
  void qrCaCancelReturnsTypedCashOut() throws Exception {
    String json = "{\"id\":\"QR-CA-1\",\"type\":\"qr\",\"status\":\"cancelled\","
        + "\"config\":{\"qr\":{\"external_pos_id\":\"POS-CA\",\"mode\":\"dynamic\"}},"
        + "\"transactions\":{\"cash_outs\":[{\"amount\":\"20.00\"}]}}";
    org.apache.http.message.BasicHttpResponse response =
        new org.apache.http.message.BasicHttpResponse(
            new org.apache.http.ProtocolVersion("HTTP", 1, 1), HttpStatus.OK, "OK");
    response.setEntity(new org.apache.http.entity.StringEntity(json, "UTF-8"));
    Mockito.doReturn(response).when(HTTP_CLIENT)
        .execute(any(HttpRequestBase.class), any(HttpContext.class));

    Order order = client.cancel("QR-CA-1", buildRequestOptions());

    Assertions.assertEquals("qr", order.getType());
    Assertions.assertEquals("POS-CA", order.getConfig().getQr().getExternalPosId());
    Assertions.assertEquals("dynamic", order.getConfig().getQr().getMode());
    Assertions.assertEquals("20.00", order.getTransactions().getCashOuts().get(0).getAmount());
    org.mockito.ArgumentCaptor<HttpRequestBase> sent =
        org.mockito.ArgumentCaptor.forClass(HttpRequestBase.class);
    Mockito.verify(HTTP_CLIENT).execute(sent.capture(), any(HttpContext.class));
    Assertions.assertEquals("POST", sent.getValue().getMethod());
    Assertions.assertEquals("/v1/orders/QR-CA-1/cancel", sent.getValue().getURI().getPath());
    Assertions.assertNotNull(sent.getValue().getFirstHeader("Authorization"));
    Assertions.assertFalse(sent.getValue() instanceof org.apache.http.HttpEntityEnclosingRequest
        && ((org.apache.http.HttpEntityEnclosingRequest) sent.getValue()).getEntity() != null);
  }

  @Test
  void walletConnectSubMerchantCreateSendsNumericDoorNumber() throws Exception {
    OrderCreateRequest request = OrderCreateRequest.builder()
        .type("online")
        .totalAmount("0.50")
        .additionalInfo(AdditionalInfoRequest.builder()
            .subMerchant(OrderSubMerchantRequest.builder()
                .addressDoorNumber(123)
                .build())
            .build())
        .build();
    org.apache.http.message.BasicHttpResponse response =
        new org.apache.http.message.BasicHttpResponse(
            new org.apache.http.ProtocolVersion("HTTP", 1, 1), HttpStatus.CREATED, "Created");
    response.setEntity(new org.apache.http.entity.StringEntity(
        "{\"id\":\"ORDBTA01KHY4WFPYXJ9Z7S5CGED7WCTP\",\"type\":\"online\","
            + "\"total_amount\":\"0.50\",\"status\":\"action_required\","
            + "\"status_detail\":\"waiting_capture\"}", "UTF-8"));
    Mockito.doReturn(response).when(HTTP_CLIENT)
        .execute(any(HttpRequestBase.class), any(HttpContext.class));

    Order order = client.create(request, buildRequestOptions());

    Assertions.assertEquals(HttpStatus.CREATED, order.getResponse().getStatusCode());
    Assertions.assertEquals("ORDBTA01KHY4WFPYXJ9Z7S5CGED7WCTP", order.getId());
    Assertions.assertEquals("action_required", order.getStatus());
    Assertions.assertEquals("waiting_capture", order.getStatusDetail());
    org.mockito.ArgumentCaptor<HttpRequestBase> sent =
        org.mockito.ArgumentCaptor.forClass(HttpRequestBase.class);
    Mockito.verify(HTTP_CLIENT).execute(sent.capture(), any(HttpContext.class));
    HttpRequestBase httpRequest = sent.getValue();
    Assertions.assertEquals("POST", httpRequest.getMethod());
    Assertions.assertEquals("/v1/orders", httpRequest.getURI().getPath());
    Assertions.assertNotNull(httpRequest.getFirstHeader("Authorization"));
    Assertions.assertNotNull(httpRequest.getFirstHeader("Content-Type"));
    Assertions.assertNotNull(httpRequest.getFirstHeader("X-Idempotency-Key"));
    JsonObject body = com.google.gson.JsonParser.parseString(
        org.apache.http.util.EntityUtils.toString(
            ((org.apache.http.HttpEntityEnclosingRequest) httpRequest).getEntity()))
        .getAsJsonObject();
    JsonObject subMerchant = body.getAsJsonObject("additional_info")
        .getAsJsonObject("sub_merchant");
    Assertions.assertTrue(subMerchant.get("address_door_number").getAsJsonPrimitive().isNumber());
    Assertions.assertEquals(123, subMerchant.get("address_door_number").getAsInt());
  }

  @Test
  void walletConnectSubMerchantSendsDocumentedFieldsAndReadsPayment() throws Exception {
    OrderCreateRequest request = OrderCreateRequest.builder()
        .type("online")
        .externalReference("ext_ref_1234")
        .totalAmount("0.50")
        .additionalInfo(AdditionalInfoRequest.builder()
            .subMerchant(OrderSubMerchantRequest.builder()
                .id("123123")
                .mcc("5462")
                .country("BRA")
                .addressDoorNumber(123)
                .addressStreet("RUA A")
                .city("Belo Horizonte")
                .documentNumber("12345678901")
                .documentType("CPF")
                .legalName("LOJINHA DO ZÉ")
                .phone("31999999999")
                .regionCode("BR")
                .regionCodeIso("BR-MG")
                .url("www.nomedofacilitador.com.br")
                .zip("30100000")
                .build())
            .build())
        .transactions(OrderTransactionRequest.builder()
            .payments(Collections.singletonList(OrderPaymentRequest.builder()
                .amount("0.50")
                .paymentMethod(OrderPaymentMethodRequest.builder()
                    .id("wallet")
                    .type("wallet")
                    .token("123abc123abc123abc123abc123abc12")
                    .build())
                .build()))
            .build())
        .build();
    String json = "{\"id\":\"ORDBTA01KHY4WFPYXJ9Z7S5CGED7WCTP\",\"type\":\"online\","
        + "\"total_amount\":\"0.50\",\"status\":\"processed\",\"status_detail\":\"accredited\","
        + "\"transactions\":{\"payments\":[{\"id\":\"PAY01KHY4WFPYXJ9Z7S5CGG0SE8KN\","
        + "\"amount\":\"0.50\",\"payment_method\":{\"id\":\"wallet\",\"type\":\"wallet\"}}]}}";
    org.apache.http.message.BasicHttpResponse response =
        new org.apache.http.message.BasicHttpResponse(
            new org.apache.http.ProtocolVersion("HTTP", 1, 1), HttpStatus.CREATED, "Created");
    response.setEntity(new org.apache.http.entity.StringEntity(json, "UTF-8"));
    Mockito.doReturn(response).when(HTTP_CLIENT)
        .execute(any(HttpRequestBase.class), any(HttpContext.class));

    Order result = client.create(request, buildRequestOptions());

    Assertions.assertEquals(HttpStatus.CREATED, result.getResponse().getStatusCode());
    Assertions.assertEquals("processed", result.getStatus());
    Assertions.assertEquals("PAY01KHY4WFPYXJ9Z7S5CGG0SE8KN",
        result.getTransactions().getPayments().get(0).getId());
    Assertions.assertEquals("wallet",
        result.getTransactions().getPayments().get(0).getPaymentMethod().getId());
    org.mockito.ArgumentCaptor<HttpRequestBase> sent =
        org.mockito.ArgumentCaptor.forClass(HttpRequestBase.class);
    Mockito.verify(HTTP_CLIENT).execute(sent.capture(), any(HttpContext.class));
    HttpRequestBase httpRequest = sent.getValue();
    Assertions.assertEquals("POST", httpRequest.getMethod());
    Assertions.assertEquals("/v1/orders", httpRequest.getURI().getPath());
    Assertions.assertNotNull(httpRequest.getFirstHeader("Authorization"));
    Assertions.assertNotNull(httpRequest.getFirstHeader("Content-Type"));
    Assertions.assertNotNull(httpRequest.getFirstHeader("X-Idempotency-Key"));
    JsonObject body = com.google.gson.JsonParser.parseString(
        org.apache.http.util.EntityUtils.toString(
            ((org.apache.http.HttpEntityEnclosingRequest) httpRequest).getEntity()))
        .getAsJsonObject();
    JsonObject subMerchant = body.getAsJsonObject("additional_info")
        .getAsJsonObject("sub_merchant");
    Assertions.assertEquals(14, subMerchant.size());
    Assertions.assertEquals("123123", subMerchant.get("id").getAsString());
    Assertions.assertEquals("5462", subMerchant.get("mcc").getAsString());
    Assertions.assertEquals("BRA", subMerchant.get("country").getAsString());
    Assertions.assertTrue(subMerchant.get("address_door_number").getAsJsonPrimitive().isNumber());
    Assertions.assertEquals(123, subMerchant.get("address_door_number").getAsInt());
    Assertions.assertEquals("RUA A", subMerchant.get("address_street").getAsString());
    Assertions.assertEquals("Belo Horizonte", subMerchant.get("city").getAsString());
    Assertions.assertEquals("12345678901", subMerchant.get("document_number").getAsString());
    Assertions.assertEquals("CPF", subMerchant.get("document_type").getAsString());
    Assertions.assertEquals("LOJINHA DO ZÉ", subMerchant.get("legal_name").getAsString());
    Assertions.assertEquals("31999999999", subMerchant.get("phone").getAsString());
    Assertions.assertEquals("BR", subMerchant.get("region_code").getAsString());
    Assertions.assertEquals("BR-MG", subMerchant.get("region_code_iso").getAsString());
    Assertions.assertEquals("www.nomedofacilitador.com.br", subMerchant.get("url").getAsString());
    Assertions.assertEquals("30100000", subMerchant.get("zip").getAsString());
    JsonObject payment = body.getAsJsonObject("transactions")
        .getAsJsonArray("payments").get(0).getAsJsonObject();
    Assertions.assertEquals("0.50", payment.get("amount").getAsString());
    Assertions.assertEquals("wallet", payment.getAsJsonObject("payment_method")
        .get("id").getAsString());
  }

  @Test
  void walletConnectGetReadsPaymentAndStatus() throws Exception {
    String json = "{\"id\":\"ORDBTA01KHY4WFPYXJ9Z7S5CGED7WCTP\",\"type\":\"online\","
        + "\"status\":\"action_required\",\"status_detail\":\"waiting_capture\","
        + "\"transactions\":{\"payments\":[{\"id\":\"PAY01KHY4WFPYXJ9Z7S5CGG0SE8KN\","
        + "\"amount\":\"0.50\",\"payment_method\":{\"id\":\"wallet\",\"type\":\"wallet\"}}]}}";
    org.apache.http.message.BasicHttpResponse response =
        new org.apache.http.message.BasicHttpResponse(
            new org.apache.http.ProtocolVersion("HTTP", 1, 1), HttpStatus.OK, "OK");
    response.setEntity(new org.apache.http.entity.StringEntity(json, "UTF-8"));
    Mockito.doReturn(response).when(HTTP_CLIENT)
        .execute(any(HttpRequestBase.class), any(HttpContext.class));

    Order result = client.get("ORDBTA01KHY4WFPYXJ9Z7S5CGED7WCTP", buildRequestOptions());

    Assertions.assertEquals(HttpStatus.OK, result.getResponse().getStatusCode());
    Assertions.assertEquals("action_required", result.getStatus());
    Assertions.assertEquals("waiting_capture", result.getStatusDetail());
    Assertions.assertEquals("0.50", result.getTransactions().getPayments().get(0).getAmount());
    Assertions.assertEquals("wallet", result.getTransactions().getPayments().get(0)
        .getPaymentMethod().getId());
    org.mockito.ArgumentCaptor<HttpRequestBase> sent =
        org.mockito.ArgumentCaptor.forClass(HttpRequestBase.class);
    Mockito.verify(HTTP_CLIENT).execute(sent.capture(), any(HttpContext.class));
    Assertions.assertEquals("GET", sent.getValue().getMethod());
    Assertions.assertEquals("/v1/orders/ORDBTA01KHY4WFPYXJ9Z7S5CGED7WCTP",
        sent.getValue().getURI().getPath());
    Assertions.assertNotNull(sent.getValue().getFirstHeader("Authorization"));
  }

  @Test
  void walletConnectCancelReadsCanceledPaymentWithoutBody() throws Exception {
    String json = "{\"id\":\"ORDBTA01KHY4WFPYXJ9Z7S5CGED7WCTP\",\"type\":\"online\","
        + "\"status\":\"canceled\",\"status_detail\":\"canceled\","
        + "\"transactions\":{\"payments\":[{\"id\":\"PAY01KHY4WFPYXJ9Z7S5CGG0SE8KN\","
        + "\"amount\":\"0.50\",\"status\":\"canceled\",\"status_detail\":\"canceled_transaction\"}]}}";
    org.apache.http.message.BasicHttpResponse response =
        new org.apache.http.message.BasicHttpResponse(
            new org.apache.http.ProtocolVersion("HTTP", 1, 1), HttpStatus.OK, "OK");
    response.setEntity(new org.apache.http.entity.StringEntity(json, "UTF-8"));
    Mockito.doReturn(response).when(HTTP_CLIENT)
        .execute(any(HttpRequestBase.class), any(HttpContext.class));

    Order result = client.cancel("ORDBTA01KHY4WFPYXJ9Z7S5CGED7WCTP", buildRequestOptions());

    Assertions.assertEquals(HttpStatus.OK, result.getResponse().getStatusCode());
    Assertions.assertEquals("canceled", result.getStatus());
    Assertions.assertEquals("PAY01KHY4WFPYXJ9Z7S5CGG0SE8KN",
        result.getTransactions().getPayments().get(0).getId());
    Assertions.assertEquals("canceled_transaction",
        result.getTransactions().getPayments().get(0).getStatusDetail());
    org.mockito.ArgumentCaptor<HttpRequestBase> sent =
        org.mockito.ArgumentCaptor.forClass(HttpRequestBase.class);
    Mockito.verify(HTTP_CLIENT).execute(sent.capture(), any(HttpContext.class));
    Assertions.assertEquals("POST", sent.getValue().getMethod());
    Assertions.assertEquals("/v1/orders/ORDBTA01KHY4WFPYXJ9Z7S5CGED7WCTP/cancel",
        sent.getValue().getURI().getPath());
    Assertions.assertNotNull(sent.getValue().getFirstHeader("Authorization"));
    Assertions.assertFalse(sent.getValue() instanceof org.apache.http.HttpEntityEnclosingRequest
        && ((org.apache.http.HttpEntityEnclosingRequest) sent.getValue()).getEntity() != null);
  }

  @Test
  void walletConnectManualCaptureCreateSendsModeAndReadsAuthorizedOrder() throws Exception {
    OrderCreateRequest request = OrderCreateRequest.builder()
        .type("online")
        .externalReference("ext_ref_1234")
        .totalAmount("0.50")
        .captureMode("manual")
        .additionalInfo(AdditionalInfoRequest.builder()
            .subMerchant(OrderSubMerchantRequest.builder()
                .id("123123")
                .addressDoorNumber(123)
                .build())
            .build())
        .transactions(OrderTransactionRequest.builder()
            .payments(Collections.singletonList(OrderPaymentRequest.builder()
                .amount("0.50")
                .paymentMethod(OrderPaymentMethodRequest.builder()
                    .id("wallet")
                    .type("wallet")
                    .token("123abc123abc123abc123abc123abc12")
                    .build())
                .build()))
            .build())
        .build();
    String json = "{\"id\":\"ORDBTA01KHY4WFPYXJ9Z7S5CGED7WCTP\",\"type\":\"online\","
        + "\"capture_mode\":\"manual\",\"status\":\"action_required\","
        + "\"status_detail\":\"waiting_capture\",\"total_amount\":\"0.50\","
        + "\"transactions\":{\"payments\":[{\"id\":\"PAY01KHY4WFPYXJ9Z7S5CGG0SE8KN\","
        + "\"amount\":\"0.50\",\"status\":\"action_required\","
        + "\"status_detail\":\"waiting_capture\","
        + "\"payment_method\":{\"id\":\"wallet\",\"type\":\"wallet\"}}]}}";
    org.apache.http.message.BasicHttpResponse response =
        new org.apache.http.message.BasicHttpResponse(
            new org.apache.http.ProtocolVersion("HTTP", 1, 1), HttpStatus.CREATED, "Created");
    response.setEntity(new org.apache.http.entity.StringEntity(json, "UTF-8"));
    Mockito.doReturn(response).when(HTTP_CLIENT)
        .execute(any(HttpRequestBase.class), any(HttpContext.class));

    Order result = client.create(request, buildRequestOptions());

    Assertions.assertEquals(HttpStatus.CREATED, result.getResponse().getStatusCode());
    Assertions.assertEquals("manual", result.getCaptureMode());
    Assertions.assertEquals("action_required", result.getStatus());
    Assertions.assertEquals("waiting_capture", result.getStatusDetail());
    Assertions.assertEquals("0.50", result.getTotalAmount());
    Assertions.assertEquals("waiting_capture",
        result.getTransactions().getPayments().get(0).getStatusDetail());
    Assertions.assertEquals("wallet",
        result.getTransactions().getPayments().get(0).getPaymentMethod().getType());
    org.mockito.ArgumentCaptor<HttpRequestBase> sent =
        org.mockito.ArgumentCaptor.forClass(HttpRequestBase.class);
    Mockito.verify(HTTP_CLIENT).execute(sent.capture(), any(HttpContext.class));
    HttpRequestBase httpRequest = sent.getValue();
    Assertions.assertEquals("POST", httpRequest.getMethod());
    Assertions.assertEquals("/v1/orders", httpRequest.getURI().getPath());
    Assertions.assertNotNull(httpRequest.getFirstHeader("Authorization"));
    Assertions.assertNotNull(httpRequest.getFirstHeader("Content-Type"));
    Assertions.assertNotNull(httpRequest.getFirstHeader("X-Idempotency-Key"));
    JsonObject body = com.google.gson.JsonParser.parseString(
        org.apache.http.util.EntityUtils.toString(
            ((org.apache.http.HttpEntityEnclosingRequest) httpRequest).getEntity()))
        .getAsJsonObject();
    Assertions.assertEquals("manual", body.get("capture_mode").getAsString());
    JsonObject subMerchant = body.getAsJsonObject("additional_info")
        .getAsJsonObject("sub_merchant");
    Assertions.assertEquals("123123", subMerchant.get("id").getAsString());
    Assertions.assertTrue(subMerchant.get("address_door_number").getAsJsonPrimitive().isNumber());
    Assertions.assertEquals(123, subMerchant.get("address_door_number").getAsInt());
    JsonObject paymentMethod = body.getAsJsonObject("transactions")
        .getAsJsonArray("payments").get(0).getAsJsonObject()
        .getAsJsonObject("payment_method");
    Assertions.assertEquals("wallet", paymentMethod.get("id").getAsString());
    Assertions.assertEquals("wallet", paymentMethod.get("type").getAsString());
    Assertions.assertEquals("123abc123abc123abc123abc123abc12",
        paymentMethod.get("token").getAsString());
  }

  private void mockCreatedRefund(String id, String status, String detail, String refundStatus)
      throws IOException {
    String json = "{\"id\":\"" + id + "\",\"status\":\"" + status
        + "\",\"status_detail\":\"" + detail
        + "\",\"transactions\":{\"refunds\":[{\"id\":\"REF-1\","
        + "\"transaction_id\":\"PAY-1\",\"reference_id\":\"ref-1\","
        + "\"amount\":\"25.00\",\"status\":\"" + refundStatus + "\"}]}}";
    org.apache.http.message.BasicHttpResponse response =
        new org.apache.http.message.BasicHttpResponse(
            new org.apache.http.ProtocolVersion("HTTP", 1, 1), HttpStatus.CREATED, "Created");
    response.setEntity(new org.apache.http.entity.StringEntity(json, "UTF-8"));
    Mockito.doReturn(response).when(HTTP_CLIENT)
        .execute(any(HttpRequestBase.class), any(HttpContext.class));
  }

  private JsonObject assertCreatedRefundRequest(String id, Order result, boolean bodyExpected)
      throws IOException {
    Assertions.assertEquals(HttpStatus.CREATED, result.getResponse().getStatusCode());
    Assertions.assertEquals(id, result.getId());
    Assertions.assertNotNull(result.getTransactions());
    org.mockito.ArgumentCaptor<HttpRequestBase> sent =
        org.mockito.ArgumentCaptor.forClass(HttpRequestBase.class);
    Mockito.verify(HTTP_CLIENT).execute(sent.capture(), any(HttpContext.class));
    HttpRequestBase httpRequest = sent.getValue();
    Assertions.assertEquals("POST", httpRequest.getMethod());
    Assertions.assertEquals("/v1/orders/" + id + "/refund", httpRequest.getURI().getPath());
    Assertions.assertNotNull(httpRequest.getFirstHeader("Authorization"));
    Assertions.assertNotNull(httpRequest.getFirstHeader("X-Idempotency-Key"));
    if (!bodyExpected) {
      Assertions.assertFalse(httpRequest instanceof org.apache.http.HttpEntityEnclosingRequest
          && ((org.apache.http.HttpEntityEnclosingRequest) httpRequest).getEntity() != null);
      return null;
    }
    Assertions.assertNotNull(httpRequest.getFirstHeader("Content-Type"));
    Assertions.assertTrue(httpRequest instanceof org.apache.http.HttpEntityEnclosingRequest);
    return com.google.gson.JsonParser.parseString(org.apache.http.util.EntityUtils.toString(
        ((org.apache.http.HttpEntityEnclosingRequest) httpRequest).getEntity())).getAsJsonObject();
  }

  private void assertRefundItem(Order order, String expectedStatus) {
    JsonObject refund = Serializer.serializeToJson(order.getTransactions())
        .getAsJsonArray("refunds").get(0).getAsJsonObject();
    Assertions.assertEquals("REF-1", refund.get("id").getAsString());
    Assertions.assertEquals("PAY-1", refund.get("transaction_id").getAsString());
    Assertions.assertEquals("25.00", refund.get("amount").getAsString());
    Assertions.assertEquals(expectedStatus, refund.get("status").getAsString());
  }

  @Test
  void pointPartialRefundCreated() throws Exception {
    mockCreatedRefund("ORD-POINT", "processed", "partially_refunded", "processed");
    Order order = client.refund("ORD-POINT", OrderRefundRequest.builder()
        .transactions(Collections.singletonList(OrderRefundPaymentRequest.builder()
            .id("PAY-1").amount("25.00").build())).build(), buildRequestOptions());
    Assertions.assertEquals("processed", order.getStatus());
    Assertions.assertEquals("partially_refunded", order.getStatusDetail());
    assertRefundItem(order, "processed");
    JsonObject body = assertCreatedRefundRequest("ORD-POINT", order, true);
    Assertions.assertEquals(1, body.size());
    Assertions.assertEquals("PAY-1", body.getAsJsonArray("transactions").get(0)
        .getAsJsonObject().get("id").getAsString());
    Assertions.assertEquals("25.00", body.getAsJsonArray("transactions").get(0)
        .getAsJsonObject().get("amount").getAsString());
  }

  @Test
  void qrTotalRefundCreatedWithoutBody() throws Exception {
    mockCreatedRefund("ORD-QR-TOTAL", "refunded", "refunded", "processing");
    Order order = client.refund("ORD-QR-TOTAL", buildRequestOptions());
    Assertions.assertEquals("refunded", order.getStatus());
    Assertions.assertEquals("refunded", order.getStatusDetail());
    assertRefundItem(order, "processing");
    assertCreatedRefundRequest("ORD-QR-TOTAL", order, false);
  }

  @Test
  void qrPartialRefundCreatedWithTransactions() throws Exception {
    mockCreatedRefund("ORD-QR-PARTIAL", "processed", "partially_refunded", "processed");
    Order order = client.refund("ORD-QR-PARTIAL", OrderRefundRequest.builder()
        .transactions(Collections.singletonList(OrderRefundPaymentRequest.builder()
            .id("PAY-1").amount("25.00").build())).build(), buildRequestOptions());
    Assertions.assertEquals("processed", order.getStatus());
    Assertions.assertEquals("partially_refunded", order.getStatusDetail());
    assertRefundItem(order, "processed");
    JsonObject body = assertCreatedRefundRequest("ORD-QR-PARTIAL", order, true);
    Assertions.assertEquals(1, body.size());
    JsonObject transaction = body.getAsJsonArray("transactions").get(0).getAsJsonObject();
    Assertions.assertEquals("PAY-1", transaction.get("id").getAsString());
    Assertions.assertEquals("25.00", transaction.get("amount").getAsString());
    Assertions.assertTrue(transaction.get("amount").getAsJsonPrimitive().isString());
  }

  @Test
  void qrCaTotalRefundCreatedWithoutBody() throws Exception {
    mockCreatedRefund("ORD-QR-CA-TOTAL", "processed", "accredited", "processing");
    Order order = client.refund("ORD-QR-CA-TOTAL", buildRequestOptions());
    Assertions.assertEquals("processed", order.getStatus());
    Assertions.assertEquals("accredited", order.getStatusDetail());
    assertRefundItem(order, "processing");
    assertCreatedRefundRequest("ORD-QR-CA-TOTAL", order, false);
  }

  @Test
  void qrCaPartialRefundCreatedWithTransactions() throws Exception {
    mockCreatedRefund("ORD-QR-CA-PARTIAL", "processed", "accredited", "processing");
    Order order = client.refund("ORD-QR-CA-PARTIAL", OrderRefundRequest.builder()
        .transactions(Collections.singletonList(OrderRefundPaymentRequest.builder()
            .id("PAY-1").amount("25.00").build())).build(), buildRequestOptions());
    Assertions.assertEquals("processed", order.getStatus());
    Assertions.assertEquals("accredited", order.getStatusDetail());
    assertRefundItem(order, "processing");
    JsonObject body = assertCreatedRefundRequest("ORD-QR-CA-PARTIAL", order, true);
    Assertions.assertEquals(1, body.size());
    JsonObject transaction = body.getAsJsonArray("transactions").get(0).getAsJsonObject();
    Assertions.assertEquals("PAY-1", transaction.get("id").getAsString());
    Assertions.assertEquals("25.00", transaction.get("amount").getAsString());
  }

  @Test
  void walletConnectTotalRefundCreatedWithoutBody() throws Exception {
    mockCreatedRefund("ORD-WALLET-TOTAL", "refunded", "refunded", "processed");
    Order order = client.refund("ORD-WALLET-TOTAL", buildRequestOptions());
    Assertions.assertEquals("refunded", order.getStatus());
    Assertions.assertEquals("refunded", order.getStatusDetail());
    assertRefundItem(order, "processed");
    assertCreatedRefundRequest("ORD-WALLET-TOTAL", order, false);
  }

  @Test
  void walletConnectPartialRefundCreatedWithTransactions() throws Exception {
    mockCreatedRefund("ORD-WALLET-PARTIAL", "processed", "partially_refunded", "processed");
    Order order = client.refund("ORD-WALLET-PARTIAL", OrderRefundRequest.builder()
        .transactions(Collections.singletonList(OrderRefundPaymentRequest.builder()
            .id("PAY-1").amount("25.00").build())).build(), buildRequestOptions());
    Assertions.assertEquals("processed", order.getStatus());
    Assertions.assertEquals("partially_refunded", order.getStatusDetail());
    assertRefundItem(order, "processed");
    JsonObject body = assertCreatedRefundRequest("ORD-WALLET-PARTIAL", order, true);
    Assertions.assertEquals(1, body.size());
    JsonObject transaction = body.getAsJsonArray("transactions").get(0).getAsJsonObject();
    Assertions.assertEquals("PAY-1", transaction.get("id").getAsString());
    Assertions.assertEquals("25.00", transaction.get("amount").getAsString());
  }

  private void mockQrRefund201(String id, boolean partial) throws IOException {
    String json = "{\"id\":\"" + id + "\",\"status\":\""
        + (partial ? "processed" : "refunded") + "\",\"status_detail\":\""
        + (partial ? "partially_refunded" : "refunded")
        + "\",\"transactions\":{\"refunds\":[{\"id\":\"REF-QR\","
        + "\"transaction_id\":\"PAY-QR\",\"reference_id\":\"QR-REF\","
        + "\"amount\":\"25.00\",\"status\":\""
        + (partial ? "processed" : "processing") + "\"}]}}";
    org.apache.http.message.BasicHttpResponse response =
        new org.apache.http.message.BasicHttpResponse(
            new org.apache.http.ProtocolVersion("HTTP", 1, 1), HttpStatus.CREATED, "Created");
    response.setEntity(new org.apache.http.entity.StringEntity(json, "UTF-8"));
    Mockito.doReturn(response).when(HTTP_CLIENT)
        .execute(any(HttpRequestBase.class), any(HttpContext.class));
  }

  private void mockQrCaRefund201(String id) throws IOException {
    String json = "{\"id\":\"" + id + "\",\"status\":\"processed\","
        + "\"status_detail\":\"accredited\",\"transactions\":{\"refunds\":[{"
        + "\"id\":\"REF-QR-CA\",\"transaction_id\":\"PAY-QR-CA\","
        + "\"reference_id\":\"CA-REF\",\"amount\":\"25.00\","
        + "\"status\":\"processing\"}]}}";
    org.apache.http.message.BasicHttpResponse response =
        new org.apache.http.message.BasicHttpResponse(
            new org.apache.http.ProtocolVersion("HTTP", 1, 1), HttpStatus.CREATED, "Created");
    response.setEntity(new org.apache.http.entity.StringEntity(json, "UTF-8"));
    Mockito.doReturn(response).when(HTTP_CLIENT)
        .execute(any(HttpRequestBase.class), any(HttpContext.class));
  }

  @Test
  void qrTotalRefund201UsesQrSchemaAndNoBody() throws Exception {
    mockQrRefund201("ORD-QR-SCHEMA-TOTAL", false);
    Order order = client.refund("ORD-QR-SCHEMA-TOTAL", buildRequestOptions());
    Assertions.assertEquals("refunded", order.getStatus());
    Assertions.assertEquals("refunded", order.getStatusDetail());
    Assertions.assertEquals("REF-QR", order.getTransactions().getRefunds().get(0).getId());
    Assertions.assertEquals("PAY-QR", order.getTransactions().getRefunds().get(0).getTransactionId());
    Assertions.assertEquals("processing", order.getTransactions().getRefunds().get(0).getStatus());
    assertCreatedRefundRequest("ORD-QR-SCHEMA-TOTAL", order, false);
  }

  @Test
  void qrPartialRefund201UsesQrSchemaAndTransactionBody() throws Exception {
    mockQrRefund201("ORD-QR-SCHEMA-PARTIAL", true);
    Order order = client.refund("ORD-QR-SCHEMA-PARTIAL", OrderRefundRequest.builder()
        .transactions(Collections.singletonList(OrderRefundPaymentRequest.builder()
            .id("PAY-QR").amount("25.00").build())).build(), buildRequestOptions());
    Assertions.assertEquals("processed", order.getStatus());
    Assertions.assertEquals("partially_refunded", order.getStatusDetail());
    Assertions.assertEquals("processed", order.getTransactions().getRefunds().get(0).getStatus());
    Assertions.assertEquals("QR-REF", order.getTransactions().getRefunds().get(0).getReferenceId());
    JsonObject body = assertCreatedRefundRequest("ORD-QR-SCHEMA-PARTIAL", order, true);
    Assertions.assertEquals(1, body.size());
    JsonObject transaction = body.getAsJsonArray("transactions").get(0).getAsJsonObject();
    Assertions.assertEquals("PAY-QR", transaction.get("id").getAsString());
    Assertions.assertTrue(transaction.get("amount").getAsJsonPrimitive().isString());
    Assertions.assertEquals("25.00", transaction.get("amount").getAsString());
  }

  @Test
  void qrCaTotalRefund201UsesQrCaSchemaAndNoBody() throws Exception {
    mockQrCaRefund201("ORD-QR-CA-SCHEMA-TOTAL");
    Order order = client.refund("ORD-QR-CA-SCHEMA-TOTAL", buildRequestOptions());
    Assertions.assertEquals("processed", order.getStatus());
    Assertions.assertEquals("accredited", order.getStatusDetail());
    Assertions.assertEquals("REF-QR-CA", order.getTransactions().getRefunds().get(0).getId());
    Assertions.assertEquals("processing", order.getTransactions().getRefunds().get(0).getStatus());
    assertCreatedRefundRequest("ORD-QR-CA-SCHEMA-TOTAL", order, false);
  }

  @Test
  void pointStatusSimulationRejectsMissingOrderId() {
    OrderEventRequest request = OrderEventRequest.builder().status("processed").build();
    Assertions.assertThrows(IllegalArgumentException.class,
        () -> client.simulateStatus(null, request, buildRequestOptions()));
  }

  @Test
  void pointStatusSimulationSendsDocumentedBodyAndAcceptsEmpty204() throws Exception {
    org.apache.http.message.BasicHttpResponse response =
        new org.apache.http.message.BasicHttpResponse(
            new org.apache.http.ProtocolVersion("HTTP", 1, 1), HttpStatus.NO_CONTENT, "No Content");
    Mockito.doReturn(response).when(HTTP_CLIENT)
        .execute(any(HttpRequestBase.class), any(HttpContext.class));

    OrderEventRequest request = OrderEventRequest.builder()
        .status("processed")
        .statusDetail("accredited")
        .paymentMethodId("visa")
        .paymentMethodType("credit_card")
        .installments(2)
        .build();
    com.mercadopago.net.MPResponse result = client.simulateStatus("ORD-POINT", request,
        buildRequestOptions());

    Assertions.assertEquals(HttpStatus.NO_CONTENT, result.getStatusCode());
    org.mockito.ArgumentCaptor<HttpRequestBase> sent =
        org.mockito.ArgumentCaptor.forClass(HttpRequestBase.class);
    Mockito.verify(HTTP_CLIENT).execute(sent.capture(), any(HttpContext.class));
    HttpRequestBase httpRequest = sent.getValue();
    Assertions.assertEquals("POST", httpRequest.getMethod());
    Assertions.assertEquals("/v1/orders/ORD-POINT/events", httpRequest.getURI().getPath());
    Assertions.assertNotNull(httpRequest.getFirstHeader("Authorization"));
    Assertions.assertNotNull(httpRequest.getFirstHeader("Content-Type"));
    JsonObject body = com.google.gson.JsonParser.parseString(
        org.apache.http.util.EntityUtils.toString(
            ((org.apache.http.HttpEntityEnclosingRequest) httpRequest).getEntity()))
        .getAsJsonObject();
    Assertions.assertEquals(5, body.size());
    Assertions.assertEquals("processed", body.get("status").getAsString());
    Assertions.assertEquals("accredited", body.get("status_detail").getAsString());
    Assertions.assertEquals("visa", body.get("payment_method_id").getAsString());
    Assertions.assertEquals("credit_card", body.get("payment_method_type").getAsString());
    Assertions.assertTrue(body.get("installments").getAsJsonPrimitive().isNumber());
    Assertions.assertEquals(2, body.get("installments").getAsInt());
  }

  @Test
  void pointStatusSimulationWithoutRequestOptionsAcceptsEmpty204() throws Exception {
    org.apache.http.message.BasicHttpResponse response =
        new org.apache.http.message.BasicHttpResponse(
            new org.apache.http.ProtocolVersion("HTTP", 1, 1), HttpStatus.NO_CONTENT, "No Content");
    Mockito.doReturn(response).when(HTTP_CLIENT)
        .execute(any(HttpRequestBase.class), any(HttpContext.class));

    com.mercadopago.net.MPResponse result = client.simulateStatus("ORD-POINT-2",
        OrderEventRequest.builder().status("canceled").build());

    Assertions.assertEquals(HttpStatus.NO_CONTENT, result.getStatusCode());
    org.mockito.ArgumentCaptor<HttpRequestBase> sent =
        org.mockito.ArgumentCaptor.forClass(HttpRequestBase.class);
    Mockito.verify(HTTP_CLIENT).execute(sent.capture(), any(HttpContext.class));
    HttpRequestBase httpRequest = sent.getValue();
    Assertions.assertEquals("POST", httpRequest.getMethod());
    Assertions.assertEquals("/v1/orders/ORD-POINT-2/events", httpRequest.getURI().getPath());
    Assertions.assertNotNull(httpRequest.getFirstHeader("Authorization"));
    Assertions.assertNotNull(httpRequest.getFirstHeader("Content-Type"));
    JsonObject body = com.google.gson.JsonParser.parseString(
        org.apache.http.util.EntityUtils.toString(
            ((org.apache.http.HttpEntityEnclosingRequest) httpRequest).getEntity()))
        .getAsJsonObject();
    Assertions.assertEquals(1, body.size());
    Assertions.assertEquals("canceled", body.get("status").getAsString());
  }

  @Test
  void qrCaPartialRefund201UsesQrCaSchemaAndTransactionBody() throws Exception {
    mockQrCaRefund201("ORD-QR-CA-SCHEMA-PARTIAL");
    Order order = client.refund("ORD-QR-CA-SCHEMA-PARTIAL", OrderRefundRequest.builder()
        .transactions(Collections.singletonList(OrderRefundPaymentRequest.builder()
            .id("PAY-QR-CA").amount("25.00").build())).build(), buildRequestOptions());
    Assertions.assertEquals(HttpStatus.CREATED, order.getResponse().getStatusCode());
    Assertions.assertEquals("processed", order.getStatus());
    Assertions.assertEquals("accredited", order.getStatusDetail());
    Assertions.assertEquals("REF-QR-CA", order.getTransactions().getRefunds().get(0).getId());
    Assertions.assertEquals("PAY-QR-CA",
        order.getTransactions().getRefunds().get(0).getTransactionId());
    Assertions.assertEquals("CA-REF", order.getTransactions().getRefunds().get(0).getReferenceId());
    Assertions.assertEquals("25.00", order.getTransactions().getRefunds().get(0).getAmount());
    Assertions.assertEquals("processing", order.getTransactions().getRefunds().get(0).getStatus());
    JsonObject body = assertCreatedRefundRequest("ORD-QR-CA-SCHEMA-PARTIAL", order, true);
    Assertions.assertEquals(1, body.size());
    JsonObject transaction = body.getAsJsonArray("transactions").get(0).getAsJsonObject();
    Assertions.assertEquals("PAY-QR-CA", transaction.get("id").getAsString());
    Assertions.assertTrue(transaction.get("amount").getAsJsonPrimitive().isString());
    Assertions.assertEquals("25.00", transaction.get("amount").getAsString());
  }

  @Test
  void walletConnectBuilderKeepsPublicSubMerchantType() throws Exception {
    OrderSubMerchantRequest merchant = OrderSubMerchantRequest.builder()
        .id("123123")
        .addressDoorNumber(123)
        .build();
    AdditionalInfoRequest info = AdditionalInfoRequest.builder().subMerchant(merchant).build();

    Assertions.assertSame(merchant, info.getSubMerchant());
    JsonObject body = Serializer.serializeToJson(OrderCreateRequest.builder()
        .type("online").totalAmount("0.50").additionalInfo(info).build());
    JsonObject serializedMerchant = body.getAsJsonObject("additional_info")
        .getAsJsonObject("sub_merchant");
    Assertions.assertEquals("123123", serializedMerchant.get("id").getAsString());
    Assertions.assertTrue(serializedMerchant.get("address_door_number")
        .getAsJsonPrimitive().isNumber());
    Assertions.assertEquals(123, serializedMerchant.get("address_door_number").getAsInt());
  }

  @Test
  void walletConnectAdditionalInfoUsesExactSubMerchantRequestType() throws Exception {
    Assertions.assertEquals(OrderSubMerchantRequest.class,
        AdditionalInfoRequest.class.getDeclaredField("subMerchant").getType());
    Assertions.assertEquals(Integer.class,
        OrderSubMerchantRequest.class.getDeclaredField("addressDoorNumber").getType());
    AdditionalInfoRequest info = AdditionalInfoRequest.builder()
        .subMerchant(OrderSubMerchantRequest.builder().id("123123").addressDoorNumber(123).build())
        .build();
    JsonObject merchant = Serializer.serializeToJson(info).getAsJsonObject("sub_merchant");
    Assertions.assertEquals("123123", merchant.get("id").getAsString());
    Assertions.assertTrue(merchant.get("address_door_number").getAsJsonPrimitive().isNumber());
  }

  @Test
  void qrTotalRefund201DeserializesRefundedTransaction() throws Exception {
    String json = "{\"id\":\"ORD-QR-201-TOTAL\",\"status\":\"refunded\","
        + "\"status_detail\":\"refunded\",\"transactions\":{\"refunds\":[{"
        + "\"id\":\"REF-QR-201-TOTAL\",\"transaction_id\":\"PAY-QR\","
        + "\"amount\":\"25.00\",\"status\":\"refunded\"}]}}";
    org.apache.http.message.BasicHttpResponse response =
        new org.apache.http.message.BasicHttpResponse(
            new org.apache.http.ProtocolVersion("HTTP", 1, 1), HttpStatus.CREATED, "Created");
    response.setEntity(new org.apache.http.entity.StringEntity(json, "UTF-8"));
    Mockito.doReturn(response).when(HTTP_CLIENT)
        .execute(any(HttpRequestBase.class), any(HttpContext.class));

    Order order = client.refund("ORD-QR-201-TOTAL", buildRequestOptions());

    Assertions.assertEquals("refunded", order.getStatus());
    Assertions.assertEquals("refunded", order.getStatusDetail());
    Assertions.assertEquals("refunded", order.getTransactions().getRefunds().get(0).getStatus());
    Assertions.assertEquals("REF-QR-201-TOTAL", order.getTransactions().getRefunds().get(0).getId());
    assertCreatedRefundRequest("ORD-QR-201-TOTAL", order, false);
  }

  @Test
  void qrPartialRefund201DeserializesPartiallyRefundedTransaction() throws Exception {
    String json = "{\"id\":\"ORD-QR-201-PARTIAL\",\"status\":\"processed\","
        + "\"status_detail\":\"partially_refunded\",\"transactions\":{\"refunds\":[{"
        + "\"id\":\"REF-QR-201-PARTIAL\",\"transaction_id\":\"PAY-QR\","
        + "\"amount\":\"25.00\",\"status\":\"partially_refunded\"}]}}";
    org.apache.http.message.BasicHttpResponse response =
        new org.apache.http.message.BasicHttpResponse(
            new org.apache.http.ProtocolVersion("HTTP", 1, 1), HttpStatus.CREATED, "Created");
    response.setEntity(new org.apache.http.entity.StringEntity(json, "UTF-8"));
    Mockito.doReturn(response).when(HTTP_CLIENT)
        .execute(any(HttpRequestBase.class), any(HttpContext.class));

    Order order = client.refund("ORD-QR-201-PARTIAL", OrderRefundRequest.builder()
        .transactions(Collections.singletonList(OrderRefundPaymentRequest.builder()
            .id("PAY-QR").amount("25.00").build())).build(), buildRequestOptions());

    Assertions.assertEquals("processed", order.getStatus());
    Assertions.assertEquals("partially_refunded", order.getStatusDetail());
    Assertions.assertEquals("partially_refunded", order.getTransactions().getRefunds().get(0).getStatus());
    Assertions.assertEquals("PAY-QR", order.getTransactions().getRefunds().get(0).getTransactionId());
    JsonObject body = assertCreatedRefundRequest("ORD-QR-201-PARTIAL", order, true);
    Assertions.assertEquals(1, body.size());
    JsonObject transaction = body.getAsJsonArray("transactions").get(0).getAsJsonObject();
    Assertions.assertEquals("PAY-QR", transaction.get("id").getAsString());
    Assertions.assertTrue(transaction.get("amount").getAsJsonPrimitive().isString());
    Assertions.assertEquals("25.00", transaction.get("amount").getAsString());
  }
}
