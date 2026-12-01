package com.mercadopago.client.order;

import static com.mercadopago.helper.MockHelper.generateHttpResponseFromFile;
import static org.mockito.ArgumentMatchers.any;

import com.google.gson.JsonObject;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.mercadopago.core.MPRequestOptions;
import com.mercadopago.net.Headers;
import java.util.HashMap;
import java.util.Map;
import org.mockito.ArgumentCaptor;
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
import org.mockito.Mockito;



class OrderClientTest extends BaseClientTest {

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
  private static final String CREATE_REFUND_QR_CA_PARTIAL_RESPONSE_FILE =
      "order/create_refund_qr_ca_partial_response.json";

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
  void createQrAndWalletConnectUsePostWithSourceSpecificBodies() throws Exception {
    OrderCreateRequest qr = OrderCreateRequest.builder()
        .type("qr")
        .externalReference("qr-ref")
        .totalAmount("12.00")
        .description("QR purchase")
        .expirationTime("PT16M")
        .transactions(OrderTransactionRequest.builder()
            .payments(Collections.singletonList(OrderPaymentRequest.builder().amount("12.00").build()))
            .build())
        .build();
    OrderCreateRequest wallet = OrderCreateRequest.builder()
        .type("online")
        .externalReference("wallet-ref")
        .totalAmount("12.00")
        .captureMode("manual")
        .transactions(OrderTransactionRequest.builder()
            .payments(Collections.singletonList(OrderPaymentRequest.builder()
                .amount("12.00")
                .paymentMethod(OrderPaymentMethodRequest.builder()
                    .id("wallet").type("wallet").token("123abc123abc123abc123abc123abc12")
                    .statementDescriptor("My Store").build())
                .build()))
            .build())
        .build();

    for (OrderCreateRequest request : Arrays.asList(qr, wallet)) {
      HttpResponse response = generateHttpResponseFromFile(CREATE_ORDER_RESPONSE_FILE, HttpStatus.CREATED);
      Mockito.doReturn(response).when(HTTP_CLIENT)
          .execute(any(HttpRequestBase.class), any(HttpContext.class));
      MPRequestOptions options = MPRequestOptions.builder()
          .customHeaders(Collections.singletonMap("X-Idempotency-Key", "create-unique-key"))
          .build();

      Order result = client.create(request, options);

      ArgumentCaptor<HttpRequestBase> sent = ArgumentCaptor.forClass(HttpRequestBase.class);
      Mockito.verify(HTTP_CLIENT, Mockito.atLeastOnce())
          .execute(sent.capture(), any(HttpContext.class));
      HttpRequestBase httpRequest = sent.getValue();
      Assertions.assertEquals("POST", httpRequest.getMethod());
      Assertions.assertEquals("/v1/orders", httpRequest.getURI().getPath());
      Assertions.assertEquals("create-unique-key",
          httpRequest.getFirstHeader("X-Idempotency-Key").getValue());
      JsonObject body = com.google.gson.JsonParser.parseString(
          org.apache.http.util.EntityUtils.toString(
              ((org.apache.http.HttpEntityEnclosingRequest) httpRequest).getEntity()))
          .getAsJsonObject();
      Assertions.assertEquals(request.getExternalReference(),
          body.get("external_reference").getAsString());
      Assertions.assertEquals("12.00", body.get("total_amount").getAsString());
      Assertions.assertEquals("12.00", body.getAsJsonObject("transactions")
          .getAsJsonArray("payments").get(0).getAsJsonObject().get("amount").getAsString());
      if (request == qr) {
        Assertions.assertEquals("qr", body.get("type").getAsString());
        Assertions.assertEquals("PT16M", body.get("expiration_time").getAsString());
        Assertions.assertFalse(body.has("capture_mode"));
      } else {
        Assertions.assertEquals("manual", body.get("capture_mode").getAsString());
        JsonObject method = body.getAsJsonObject("transactions")
            .getAsJsonArray("payments").get(0).getAsJsonObject()
            .getAsJsonObject("payment_method");
        Assertions.assertEquals("wallet", method.get("id").getAsString());
        Assertions.assertEquals("wallet", method.get("type").getAsString());
        Assertions.assertEquals("My Store", method.get("statement_descriptor").getAsString());
      }
      Assertions.assertNotNull(result);
      Assertions.assertEquals(HttpStatus.CREATED, result.getResponse().getStatusCode());
      Assertions.assertEquals("123", result.getId());
    }
  }

  @Test
  void createQrCaUsesPostWithQrConfigurationAndTyped201Response() throws Exception {
    OrderCreateRequest request = OrderCreateRequest.builder()
        .type("qr")
        .externalReference("qr-ca-ref")
        .totalAmount("12.00")
        .description("QR CA purchase")
        .expirationTime("PT16M")
        .config(OrderConfigRequest.builder()
            .qr(OrderQrConfigRequest.builder()
                .externalPosId("EXTERNALPOS019285")
                .mode("dynamic")
                .build())
            .build())
        .transactions(OrderTransactionRequest.builder()
            .payments(Collections.singletonList(OrderPaymentRequest.builder().amount("12.00").build()))
            .build())
        .build();
    String id = "ORD00001111222233334444555566";
    String json = "{\"id\":\"" + id + "\",\"type\":\"qr\",\"status\":\"created\","
        + "\"status_detail\":\"created\",\"currency\":\"ARS\","
        + "\"total_amount\":\"12.00\",\"expiration_time\":\"PT16M\","
        + "\"config\":{\"qr\":{\"external_pos_id\":\"EXTERNALPOS019285\",\"mode\":\"dynamic\"}}";
    json += "}";
    Mockito.doReturn(MockHelper.generateHttpResponseFromString(json, HttpStatus.CREATED))
        .when(HTTP_CLIENT).execute(any(HttpRequestBase.class), any(HttpContext.class));
    MPRequestOptions options = MPRequestOptions.builder()
        .customHeaders(Collections.singletonMap("X-Idempotency-Key", "qr-ca-create-key"))
        .build();

    Order order = client.create(request, options);

    ArgumentCaptor<HttpRequestBase> sent = ArgumentCaptor.forClass(HttpRequestBase.class);
    Mockito.verify(HTTP_CLIENT).execute(sent.capture(), any(HttpContext.class));
    HttpRequestBase httpRequest = sent.getValue();
    Assertions.assertEquals("POST", httpRequest.getMethod());
    Assertions.assertEquals("/v1/orders", httpRequest.getURI().getPath());
    Assertions.assertEquals("qr-ca-create-key",
        httpRequest.getFirstHeader("X-Idempotency-Key").getValue());
    JsonObject body = MockHelper.generateJsonElementFromUriRequest(httpRequest).getAsJsonObject();
    Assertions.assertEquals("qr", body.get("type").getAsString());
    Assertions.assertEquals("qr-ca-ref", body.get("external_reference").getAsString());
    Assertions.assertEquals("12.00", body.get("total_amount").getAsString());
    Assertions.assertEquals("QR CA purchase", body.get("description").getAsString());
    Assertions.assertEquals("PT16M", body.get("expiration_time").getAsString());
    JsonObject qrConfig = body.getAsJsonObject("config").getAsJsonObject("qr");
    Assertions.assertEquals("EXTERNALPOS019285", qrConfig.get("external_pos_id").getAsString());
    Assertions.assertEquals("dynamic", qrConfig.get("mode").getAsString());
    Assertions.assertEquals("12.00", body.getAsJsonObject("transactions")
        .getAsJsonArray("payments").get(0).getAsJsonObject().get("amount").getAsString());
    Assertions.assertFalse(body.has("capture_mode"));
    Assertions.assertEquals(HttpStatus.CREATED, order.getResponse().getStatusCode());
    Assertions.assertEquals(id, order.getId());
    Assertions.assertEquals("created", order.getStatus());
    Assertions.assertEquals("ARS", order.getCurrency());
    Assertions.assertEquals("dynamic", order.getConfig().getQr().getMode());
  }

  /* The QR CA request with config.qr is covered by the focused test above.
  @Test
  void createQrCaUsesPostWithQrConfigurationAndTyped201Response() throws Exception {
    OrderCreateRequest request = OrderCreateRequest.builder()
        .type("qr").externalReference("qr-ca-ref").totalAmount("12.00")
        .description("QR CA purchase").expirationTime("PT16M")
        .transactions(OrderTransactionRequest.builder()
            .payments(Collections.singletonList(OrderPaymentRequest.builder().amount("12.00").build()))
            .build())
        .build();
    String id = "ORD00001111222233334444555566";
    String json = "{\"id\":\"" + id + "\",\"type\":\"qr\",\"status\":\"created\","
        + "\"status_detail\":\"created\",\"currency\":\"ARS\","
        + "\"total_amount\":\"12.00\",\"expiration_time\":\"PT16M\"}";
    Mockito.doReturn(MockHelper.generateHttpResponseFromString(json, HttpStatus.CREATED))
        .when(HTTP_CLIENT).execute(any(HttpRequestBase.class), any(HttpContext.class));
    MPRequestOptions options = MPRequestOptions.builder()
        .customHeaders(Collections.singletonMap("X-Idempotency-Key", "qr-ca-create-key"))
        .build();

    Order order = client.create(request, options);

    ArgumentCaptor<HttpRequestBase> sent = ArgumentCaptor.forClass(HttpRequestBase.class);
    Mockito.verify(HTTP_CLIENT).execute(sent.capture(), any(HttpContext.class));
    HttpRequestBase httpRequest = sent.getValue();
    Assertions.assertEquals("POST", httpRequest.getMethod());
    Assertions.assertEquals("/v1/orders", httpRequest.getURI().getPath());
    Assertions.assertEquals("qr-ca-create-key",
        httpRequest.getFirstHeader("X-Idempotency-Key").getValue());
    JsonObject body = MockHelper.generateJsonElementFromUriRequest(httpRequest).getAsJsonObject();
    Assertions.assertEquals("qr", body.get("type").getAsString());
    Assertions.assertEquals("qr-ca-ref", body.get("external_reference").getAsString());
    Assertions.assertEquals("12.00", body.get("total_amount").getAsString());
    Assertions.assertEquals("QR CA purchase", body.get("description").getAsString());
    Assertions.assertEquals("PT16M", body.get("expiration_time").getAsString());
    Assertions.assertEquals("12.00", body.getAsJsonObject("transactions")
        .getAsJsonArray("payments").get(0).getAsJsonObject().get("amount").getAsString());
    Assertions.assertFalse(body.has("capture_mode"));
    Assertions.assertEquals(HttpStatus.CREATED, order.getResponse().getStatusCode());
    Assertions.assertEquals(id, order.getId());
    Assertions.assertEquals("created", order.getStatus());
    Assertions.assertEquals("ARS", order.getCurrency());
  }

  */

  @Test
  void refundQrTotalUsesBodylessPostAndOwn201Response() throws Exception {
    String id = "01JCK2RRKV10XVTEBJR598QH9Z";
    Mockito.doReturn(generateHttpResponseFromFile(CREATE_REFUND_TOTAL_RESPONSE_FILE, HttpStatus.CREATED))
        .when(HTTP_CLIENT).execute(any(HttpRequestBase.class), any(HttpContext.class));
    MPRequestOptions options = MPRequestOptions.builder()
        .customHeaders(Collections.singletonMap("X-Idempotency-Key", "qr-total-key")).build();

    Order order = client.refund(id, options);

    ArgumentCaptor<HttpRequestBase> sent = ArgumentCaptor.forClass(HttpRequestBase.class);
    Mockito.verify(HTTP_CLIENT, Mockito.atLeastOnce())
        .execute(sent.capture(), any(HttpContext.class));
    HttpRequestBase request = sent.getValue();
    Assertions.assertEquals("POST", request.getMethod());
    Assertions.assertEquals("/v1/orders/" + id + "/refund", request.getURI().getPath());
    Assertions.assertEquals("qr-total-key", request.getFirstHeader("X-Idempotency-Key").getValue());
    Assertions.assertNull(MockHelper.generateJsonElementFromUriRequest(request));
    Assertions.assertEquals(HttpStatus.CREATED, order.getResponse().getStatusCode());
    Assertions.assertEquals(id, order.getId());
    Assertions.assertEquals("refunded", order.getStatus());
    Assertions.assertEquals("refunded", order.getStatusDetail());
    Assertions.assertEquals("processed", order.getTransactions().getRefunds().get(0).getStatus());
  }

  @Test
  void refundQrPartialUsesTransactionsPostAndOwn201Response() throws Exception {
    String id = "01JCK7NYARQB4J3RN0SX6SSB2C";
    Mockito.doReturn(generateHttpResponseFromFile(CREATE_REFUND_PARTIAL_RESPONSE_FILE, HttpStatus.CREATED))
        .when(HTTP_CLIENT).execute(any(HttpRequestBase.class), any(HttpContext.class));
    OrderRefundRequest refund = OrderRefundRequest.builder()
        .transactions(Collections.singletonList(OrderRefundPaymentRequest.builder()
            .id("pay_01JCK7NYARQB4J3RN0SX81MCPM").amount("100.00").build())).build();
    MPRequestOptions options = MPRequestOptions.builder()
        .customHeaders(Collections.singletonMap("X-Idempotency-Key", "qr-partial-key")).build();

    Order order = client.refund(id, refund, options);

    ArgumentCaptor<HttpRequestBase> sent = ArgumentCaptor.forClass(HttpRequestBase.class);
    Mockito.verify(HTTP_CLIENT, Mockito.atLeastOnce())
        .execute(sent.capture(), any(HttpContext.class));
    HttpRequestBase request = sent.getValue();
    Assertions.assertEquals("POST", request.getMethod());
    Assertions.assertEquals("/v1/orders/" + id + "/refund", request.getURI().getPath());
    Assertions.assertEquals("qr-partial-key", request.getFirstHeader("X-Idempotency-Key").getValue());
    JsonObject body = MockHelper.generateJsonElementFromUriRequest(request).getAsJsonObject();
    Assertions.assertEquals(1, body.size());
    JsonObject payment = body.getAsJsonArray("transactions").get(0).getAsJsonObject();
    Assertions.assertEquals("pay_01JCK7NYARQB4J3RN0SX81MCPM", payment.get("id").getAsString());
    Assertions.assertEquals("100.00", payment.get("amount").getAsString());
    Assertions.assertEquals(HttpStatus.CREATED, order.getResponse().getStatusCode());
    Assertions.assertEquals(id, order.getId());
    Assertions.assertEquals("processed", order.getStatus());
    Assertions.assertEquals("partially_refunded", order.getStatusDetail());
    Assertions.assertEquals("processed", order.getTransactions().getRefunds().get(0).getStatus());
  }

  @Test
  void refundQrCaPartialKeepsOrderAndRefundStatusesDistinct() throws Exception {
    String id = "ORD0000ABCD222233334444555566";
    Mockito.doReturn(generateHttpResponseFromFile(CREATE_REFUND_QR_CA_PARTIAL_RESPONSE_FILE,
        HttpStatus.CREATED)).when(HTTP_CLIENT)
        .execute(any(HttpRequestBase.class), any(HttpContext.class));
    OrderRefundRequest refund = OrderRefundRequest.builder()
        .transactions(Collections.singletonList(OrderRefundPaymentRequest.builder()
            .id("PAY01J67CQQH5904WDBVZEM4JMEP3").amount("50.00").build())).build();
    MPRequestOptions options = MPRequestOptions.builder()
        .customHeaders(Collections.singletonMap("X-Idempotency-Key", "qr-ca-partial-key")).build();

    Order order = client.refund(id, refund, options);

    ArgumentCaptor<HttpRequestBase> sent = ArgumentCaptor.forClass(HttpRequestBase.class);
    Mockito.verify(HTTP_CLIENT, Mockito.atLeastOnce())
        .execute(sent.capture(), any(HttpContext.class));
    HttpRequestBase request = sent.getValue();
    Assertions.assertEquals("POST", request.getMethod());
    Assertions.assertEquals("/v1/orders/" + id + "/refund", request.getURI().getPath());
    Assertions.assertEquals("qr-ca-partial-key", request.getFirstHeader("X-Idempotency-Key").getValue());
    JsonObject body = MockHelper.generateJsonElementFromUriRequest(request).getAsJsonObject();
    Assertions.assertEquals(1, body.size());
    JsonObject payment = body.getAsJsonArray("transactions").get(0).getAsJsonObject();
    Assertions.assertEquals("PAY01J67CQQH5904WDBVZEM4JMEP3", payment.get("id").getAsString());
    Assertions.assertEquals("50.00", payment.get("amount").getAsString());
    Assertions.assertEquals(HttpStatus.CREATED, order.getResponse().getStatusCode());
    Assertions.assertEquals(id, order.getId());
    Assertions.assertEquals("processed", order.getStatus());
    Assertions.assertEquals("accredited", order.getStatusDetail());
    Assertions.assertEquals("processing", order.getTransactions().getRefunds().get(0).getStatus());
  }

  @Test
  void refundPointTotalKeepsProcessingRefundStatus() throws Exception {
    String id = "ORD00001111222233334444555566";
    String json = "{\"id\":\"" + id + "\",\"status\":\"refunded\","
        + "\"status_detail\":\"refunded\",\"transactions\":{\"refunds\":[{"
        + "\"id\":\"REF01J67CQQH5904WDBVZEM1234D\",\"status\":\"processing\","
        + "\"transaction_id\":\"PAY01J67CQQH5904WDBVZEM4JMEP3\"}]}}";
    Mockito.doReturn(MockHelper.generateHttpResponseFromString(json, HttpStatus.CREATED))
        .when(HTTP_CLIENT).execute(any(HttpRequestBase.class), any(HttpContext.class));
    MPRequestOptions options = MPRequestOptions.builder()
        .customHeaders(Collections.singletonMap("X-Idempotency-Key", "point-total-key")).build();

    Order order = client.refund(id, options);

    ArgumentCaptor<HttpRequestBase> sent = ArgumentCaptor.forClass(HttpRequestBase.class);
    Mockito.verify(HTTP_CLIENT, Mockito.atLeastOnce())
        .execute(sent.capture(), any(HttpContext.class));
    HttpRequestBase request = sent.getValue();
    Assertions.assertEquals("POST", request.getMethod());
    Assertions.assertEquals("/v1/orders/" + id + "/refund", request.getURI().getPath());
    Assertions.assertEquals("point-total-key", request.getFirstHeader("X-Idempotency-Key").getValue());
    Assertions.assertNull(MockHelper.generateJsonElementFromUriRequest(request));
    Assertions.assertEquals(HttpStatus.CREATED, order.getResponse().getStatusCode());
    Assertions.assertEquals(id, order.getId());
    Assertions.assertEquals("refunded", order.getStatus());
    Assertions.assertEquals("refunded", order.getStatusDetail());
    Assertions.assertEquals("processing", order.getTransactions().getRefunds().get(0).getStatus());
  }

  @Test
  void refundWalletConnectPartialUsesOwnTransactionAndResponse() throws Exception {
    String id = "ORDBTA01KHY4WFPYXJ9Z7S5CGED7WCTP";
    String json = "{\"id\":\"" + id + "\",\"status\":\"processed\","
        + "\"status_detail\":\"partially_refunded\",\"transactions\":{\"refunds\":[{"
        + "\"id\":\"REF01KJZ0BPKX0BQ0KG1VPBMJDX9G\",\"status\":\"processed\","
        + "\"reference_id\":\"\",\"amount\":\"0.25\","
        + "\"transaction_id\":\"PAY01KHY4WFPYXJ9Z7S5CGG0SE8KN\"}]}}";
    Mockito.doReturn(MockHelper.generateHttpResponseFromString(json, HttpStatus.CREATED))
        .when(HTTP_CLIENT).execute(any(HttpRequestBase.class), any(HttpContext.class));
    OrderRefundRequest refund = OrderRefundRequest.builder()
        .transactions(Collections.singletonList(OrderRefundPaymentRequest.builder()
            .id("PAY01KHY4WFPYXJ9Z7S5CGG0SE8KN").amount("0.25").build())).build();
    MPRequestOptions options = MPRequestOptions.builder()
        .customHeaders(Collections.singletonMap("X-Idempotency-Key", "wallet-partial-key")).build();

    Order order = client.refund(id, refund, options);

    ArgumentCaptor<HttpRequestBase> sent = ArgumentCaptor.forClass(HttpRequestBase.class);
    Mockito.verify(HTTP_CLIENT, Mockito.atLeastOnce())
        .execute(sent.capture(), any(HttpContext.class));
    HttpRequestBase request = sent.getValue();
    Assertions.assertEquals("POST", request.getMethod());
    Assertions.assertEquals("/v1/orders/" + id + "/refund", request.getURI().getPath());
    Assertions.assertEquals("wallet-partial-key", request.getFirstHeader("X-Idempotency-Key").getValue());
    JsonObject body = MockHelper.generateJsonElementFromUriRequest(request).getAsJsonObject();
    Assertions.assertEquals(1, body.size());
    JsonObject payment = body.getAsJsonArray("transactions").get(0).getAsJsonObject();
    Assertions.assertEquals("PAY01KHY4WFPYXJ9Z7S5CGG0SE8KN", payment.get("id").getAsString());
    Assertions.assertEquals("0.25", payment.get("amount").getAsString());
    Assertions.assertEquals(HttpStatus.CREATED, order.getResponse().getStatusCode());
    Assertions.assertEquals(id, order.getId());
    Assertions.assertEquals("processed", order.getStatus());
    Assertions.assertEquals("partially_refunded", order.getStatusDetail());
    Assertions.assertEquals("processed", order.getTransactions().getRefunds().get(0).getStatus());
  }

  @Test
  void refundWalletConnectTotalSendsNoTransactions() throws Exception {
    String id = "ORDBTA01KHY4WFPYXJ9Z7S5CGED7WCTP";
    String json = "{\"id\":\"" + id + "\",\"status\":\"refunded\","
        + "\"status_detail\":\"refunded\",\"transactions\":{\"refunds\":[{"
        + "\"id\":\"REF01KJZ0BPKX0BQ0KG1VPBMJDX9G\",\"status\":\"processed\","
        + "\"reference_id\":\"\",\"amount\":\"0.50\","
        + "\"transaction_id\":\"PAY01KHY4WFPYXJ9Z7S5CGG0SE8KN\"}]}}";
    Mockito.doReturn(MockHelper.generateHttpResponseFromString(json, HttpStatus.CREATED))
        .when(HTTP_CLIENT).execute(any(HttpRequestBase.class), any(HttpContext.class));
    MPRequestOptions options = MPRequestOptions.builder()
        .customHeaders(Collections.singletonMap("X-Idempotency-Key", "wallet-total-key"))
        .build();

    Order order = client.refund(id, options);

    ArgumentCaptor<HttpRequestBase> sent = ArgumentCaptor.forClass(HttpRequestBase.class);
    Mockito.verify(HTTP_CLIENT, Mockito.atLeastOnce())
        .execute(sent.capture(), any(HttpContext.class));
    HttpRequestBase request = sent.getValue();
    Assertions.assertEquals("POST", request.getMethod());
    Assertions.assertEquals("/v1/orders/" + id + "/refund", request.getURI().getPath());
    Assertions.assertEquals("wallet-total-key", request.getFirstHeader("X-Idempotency-Key").getValue());
    Assertions.assertNull(MockHelper.generateJsonElementFromUriRequest(request));
    Assertions.assertEquals(HttpStatus.CREATED, order.getResponse().getStatusCode());
    Assertions.assertEquals(id, order.getId());
    Assertions.assertEquals("refunded", order.getStatus());
    Assertions.assertEquals("refunded", order.getStatusDetail());
    Assertions.assertEquals("processed", order.getTransactions().getRefunds().get(0).getStatus());
  }

  @Test
  void refundPointPartialKeepsProcessedOrderAndRefundIndependent() throws Exception {
    String id = "ORD00001111222233334444555566";
    String json = "{\"id\":\"" + id + "\",\"status\":\"processed\","
        + "\"status_detail\":\"partially_refunded\",\"transactions\":{\"refunds\":[{"
        + "\"id\":\"REF01J67CQQH5904WDBVZEM1234D\",\"status\":\"processed\","
        + "\"transaction_id\":\"PAY01J67CQQH5904WDBVZEM4JMEP3\","
        + "\"amount\":\"50.00\"}]}}";
    Mockito.doReturn(MockHelper.generateHttpResponseFromString(json, HttpStatus.CREATED))
        .when(HTTP_CLIENT).execute(any(HttpRequestBase.class), any(HttpContext.class));
    OrderRefundRequest refund = OrderRefundRequest.builder()
        .transactions(Collections.singletonList(OrderRefundPaymentRequest.builder()
            .id("PAY01J67CQQH5904WDBVZEM4JMEP3").amount("50.00").build())).build();
    MPRequestOptions options = MPRequestOptions.builder()
        .customHeaders(Collections.singletonMap("X-Idempotency-Key", "point-partial-key"))
        .build();

    Order order = client.refund(id, refund, options);

    ArgumentCaptor<HttpRequestBase> sent = ArgumentCaptor.forClass(HttpRequestBase.class);
    Mockito.verify(HTTP_CLIENT, Mockito.atLeastOnce())
        .execute(sent.capture(), any(HttpContext.class));
    HttpRequestBase request = sent.getValue();
    Assertions.assertEquals("POST", request.getMethod());
    Assertions.assertEquals("/v1/orders/" + id + "/refund", request.getURI().getPath());
    Assertions.assertEquals("point-partial-key", request.getFirstHeader("X-Idempotency-Key").getValue());
    JsonObject body = MockHelper.generateJsonElementFromUriRequest(request).getAsJsonObject();
    Assertions.assertEquals(1, body.size());
    Assertions.assertEquals(1, body.getAsJsonArray("transactions").size());
    JsonObject payment = body.getAsJsonArray("transactions").get(0).getAsJsonObject();
    Assertions.assertEquals(2, payment.size());
    Assertions.assertEquals("PAY01J67CQQH5904WDBVZEM4JMEP3", payment.get("id").getAsString());
    Assertions.assertEquals("50.00", payment.get("amount").getAsString());
    Assertions.assertEquals(HttpStatus.CREATED, order.getResponse().getStatusCode());
    Assertions.assertEquals(id, order.getId());
    Assertions.assertEquals("processed", order.getStatus());
    Assertions.assertEquals("partially_refunded", order.getStatusDetail());
    Assertions.assertEquals("processed", order.getTransactions().getRefunds().get(0).getStatus());
  }

  @Test
  void refundCheckoutProSplitsUseParticipantUserId() throws Exception {
    String id = "01JCK2RRKV10XVTEBJR598QH9Z";
    Mockito.doReturn(generateHttpResponseFromFile(CREATE_REFUND_TOTAL_RESPONSE_FILE, HttpStatus.CREATED))
        .when(HTTP_CLIENT).execute(any(HttpRequestBase.class), any(HttpContext.class));
    OrderRefundRequest refund = OrderRefundRequest.builder()
        .splits(Collections.singletonList(OrderRefundSplitRequest.builder()
            .userId(123456).amount("50.00").build()))
        .build();
    MPRequestOptions options = MPRequestOptions.builder()
        .customHeaders(Collections.singletonMap("X-Idempotency-Key", "split-user-key"))
        .build();

    Order order = client.refund(id, refund, options);

    ArgumentCaptor<HttpRequestBase> sent = ArgumentCaptor.forClass(HttpRequestBase.class);
    Mockito.verify(HTTP_CLIENT, Mockito.atLeastOnce())
        .execute(sent.capture(), any(HttpContext.class));
    HttpRequestBase request = sent.getValue();
    Assertions.assertEquals("POST", request.getMethod());
    Assertions.assertEquals("/v1/orders/" + id + "/refund", request.getURI().getPath());
    Assertions.assertEquals("split-user-key", request.getFirstHeader("X-Idempotency-Key").getValue());
    JsonObject body = MockHelper.generateJsonElementFromUriRequest(request).getAsJsonObject();
    Assertions.assertEquals(1, body.size());
    JsonObject split = body.getAsJsonArray("splits").get(0).getAsJsonObject();
    Assertions.assertEquals(2, split.size());
    Assertions.assertEquals(123456, split.get("user_id").getAsInt());
    Assertions.assertEquals("50.00", split.get("amount").getAsString());
    Assertions.assertFalse(split.has("receiver_id"));
    Assertions.assertEquals(HttpStatus.CREATED, order.getResponse().getStatusCode());
    Assertions.assertEquals(id, order.getId());
    Assertions.assertEquals("refunded", order.getStatus());
  }

  @Test
  void refundCheckoutProSplitCanOmitAmount() throws Exception {
    String id = "01JCK2RRKV10XVTEBJR598QH9Z";
    Mockito.doReturn(generateHttpResponseFromFile(CREATE_REFUND_TOTAL_RESPONSE_FILE, HttpStatus.CREATED))
        .when(HTTP_CLIENT).execute(any(HttpRequestBase.class), any(HttpContext.class));
    OrderRefundRequest refund = OrderRefundRequest.builder()
        .splits(Collections.singletonList(OrderRefundSplitRequest.builder().userId(123456).build()))
        .build();

    Order order = client.refund(id, refund);

    ArgumentCaptor<HttpRequestBase> sent = ArgumentCaptor.forClass(HttpRequestBase.class);
    Mockito.verify(HTTP_CLIENT, Mockito.atLeastOnce())
        .execute(sent.capture(), any(HttpContext.class));
    JsonObject body = MockHelper.generateJsonElementFromUriRequest(sent.getValue()).getAsJsonObject();
    Assertions.assertEquals(1, body.size());
    JsonObject split = body.getAsJsonArray("splits").get(0).getAsJsonObject();
    Assertions.assertEquals(1, split.size());
    Assertions.assertEquals(123456, split.get("user_id").getAsInt());
    Assertions.assertFalse(split.has("amount"));
    Assertions.assertEquals(HttpStatus.CREATED, order.getResponse().getStatusCode());
    Assertions.assertEquals(id, order.getId());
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
  void getQrCaQrAndWalletConnectWithoutBody() throws Exception {
    String[] ids = {"ORD00001111222233334444555566", "ORD0000ABCD222233334444555566",
        "ORDBTA01KHY4WFPYXJ9Z7S5CGED7WCTP"};
    String[] json = {
        "{\"id\":\"" + ids[0] + "\",\"type\":\"qr\",\"status\":\"created\","
            + "\"currency\":\"ARS\",\"total_amount\":\"12.00\",\"expiration_time\":\"PT16M\"}",
        "{\"id\":\"" + ids[1] + "\",\"type\":\"qr\",\"status\":\"created\","
            + "\"currency\":\"BRL\",\"total_amount\":\"12.00\",\"processing_mode\":\"automatic\"}",
        "{\"id\":\"" + ids[2] + "\",\"type\":\"online\",\"status\":\"action_required\","
            + "\"capture_mode\":\"manual\",\"total_paid_amount\":\"0.00\",\"total_amount\":\"0.50\"}"
    };
    for (int i = 0; i < ids.length; i++) {
      Mockito.doReturn(MockHelper.generateHttpResponseFromString(json[i], HttpStatus.OK))
          .when(HTTP_CLIENT).execute(any(HttpRequestBase.class), any(HttpContext.class));
      MPRequestOptions options = MPRequestOptions.builder()
          .customHeaders(Collections.singletonMap("X-Trace-Order", "lookup-" + i)).build();

      Order order = client.get(ids[i], options);

      ArgumentCaptor<HttpRequestBase> sent = ArgumentCaptor.forClass(HttpRequestBase.class);
      Mockito.verify(HTTP_CLIENT, Mockito.atLeastOnce())
          .execute(sent.capture(), any(HttpContext.class));
      HttpRequestBase request = sent.getValue();
      Assertions.assertEquals("GET", request.getMethod());
      Assertions.assertEquals("/v1/orders/" + ids[i], request.getURI().getPath());
      Assertions.assertFalse(request instanceof org.apache.http.HttpEntityEnclosingRequest);
      Assertions.assertEquals("lookup-" + i, request.getFirstHeader("X-Trace-Order").getValue());
      Assertions.assertEquals(ids[i], order.getId());
      Assertions.assertEquals(HttpStatus.OK, order.getResponse().getStatusCode());
      Assertions.assertEquals(i == 2 ? "online" : "qr", order.getType());
      Assertions.assertEquals(i == 2 ? "manual" : null, order.getCaptureMode());
      Assertions.assertEquals(i == 2 ? "0.00" : null, order.getTotalPaidAmount());
    }
  }

  @Test
  void cancelQrCaQrAndWalletConnectWithoutBody() throws Exception {
    String[] ids = {"ORD00001111222233334444555566", "ORD0000ABCD222233334444555566",
        "ORDBTA01KHY4WFPYXJ9Z7S5CGED7WCTP"};
    for (int i = 0; i < ids.length; i++) {
      String json = "{\"id\":\"" + ids[i] + "\",\"status\":\"canceled\","
          + "\"status_detail\":\"canceled\",\"type\":\"" + (i == 2 ? "online" : "qr")
          + "\",\"total_amount\":\"0.50\"}";
      Mockito.doReturn(MockHelper.generateHttpResponseFromString(json, HttpStatus.OK))
          .when(HTTP_CLIENT).execute(any(HttpRequestBase.class), any(HttpContext.class));
      MPRequestOptions options = MPRequestOptions.builder().customHeaders(
          Collections.singletonMap("X-Idempotency-Key", "cancel-key-" + i)).build();

      Order order = client.cancel(ids[i], options);

      ArgumentCaptor<HttpRequestBase> sent = ArgumentCaptor.forClass(HttpRequestBase.class);
      Mockito.verify(HTTP_CLIENT, Mockito.atLeastOnce())
          .execute(sent.capture(), any(HttpContext.class));
      HttpRequestBase request = sent.getValue();
      Assertions.assertEquals("POST", request.getMethod());
      Assertions.assertEquals("/v1/orders/" + ids[i] + "/cancel", request.getURI().getPath());
      Assertions.assertEquals("cancel-key-" + i,
          request.getFirstHeader("X-Idempotency-Key").getValue());
      Assertions.assertNull(MockHelper.generateJsonElementFromUriRequest(request));
      Assertions.assertEquals(ids[i], order.getId());
      Assertions.assertEquals("canceled", order.getStatus());
      Assertions.assertEquals("canceled", order.getStatusDetail());
      Assertions.assertEquals(HttpStatus.OK, order.getResponse().getStatusCode());
    }
  }
}
