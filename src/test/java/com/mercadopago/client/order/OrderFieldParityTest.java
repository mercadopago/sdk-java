package com.mercadopago.client.order;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mercadopago.resources.order.Order;
import com.mercadopago.serialization.Serializer;
import java.util.Collections;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class OrderFieldParityTest {
  @Test
  void optionalQrFieldsKeepStringsFalseAndNumericCashierId() {
    OrderCreateRequest request = OrderCreateRequest.builder()
        .transactions(OrderTransactionRequest.builder().cashOuts(Collections.singletonList(
            OrderCashOutRequest.builder().amount("25.00")
                .additionalInfo(OrderCashOutAdditionalInfoRequest.builder()
                    .agencyType("agency").bankServiceCode("code")
                    .externalCashierId(0L).fixedAmount(false).build()).build())).build())
        .taxes(Collections.singletonList(OrderTaxRequest.builder()
            .payerCondition("payment_taxable_iva").type("IVA").value("10.00").build()))
        .discounts(OrderDiscountsRequest.builder().paymentMethods(Collections.singletonList(
            OrderDiscountPaymentMethodRequest.builder().type("account_money")
                .newTotalAmount("45.00").build())).build())
        .items(Collections.singletonList(OrderItemRequest.builder().unitMeasure("unit")
            .externalCategories(Collections.singletonList(
                OrderExternalCategoryRequest.builder().id("electronics").build())).build()))
        .shipment(OrderShipmentRequest.builder().address(OrderReceiverAddressRequest.builder()
            .country("AR").city("city").state("state").complement("door").build()).build())
        .build();
    JsonObject actual = Serializer.serializeToJson(request);
    JsonObject expected = JsonParser.parseString("{"
        + "\"transactions\":{\"cash_outs\":[{\"amount\":\"25.00\",\"additional_info\":{"
        + "\"agency_type\":\"agency\",\"bank_service_code\":\"code\","
        + "\"external_cashier_id\":0,\"fixed_amount\":false}}]},"
        + "\"taxes\":[{\"payer_condition\":\"payment_taxable_iva\",\"type\":\"IVA\",\"value\":\"10.00\"}],"
        + "\"discounts\":{\"payment_methods\":[{\"type\":\"account_money\",\"new_total_amount\":\"45.00\"}]},"
        + "\"items\":[{\"unit_measure\":\"unit\",\"external_categories\":[{\"id\":\"electronics\"}]}],"
        + "\"shipment\":{\"address\":{\"country\":\"AR\",\"city\":\"city\",\"state\":\"state\",\"complement\":\"door\"}}}"
    ).getAsJsonObject();
    Assertions.assertEquals(expected, actual);
  }

  @Test
  void responseModelsPreserveShippingCardSplitsAndCashOutDetails() throws Exception {
    String json = "{\"id\":\"ORD-FIELDS\",\"splits\":[{\"receiver_id\":\"owner\","
        + "\"receiver_type\":\"owner\",\"amount\":\"50.00\",\"description\":\"Allocation\"}],"
        + "\"config\":{\"split_rules\":{\"amount_type\":\"fixed\"},\"location\":{\"state_id\":\"AR-B\"},"
        + "\"qr\":{\"external_pos_id\":\"POS\",\"mode\":\"dynamic\"}},"
        + "\"shipment\":{\"mode\":\"custom\",\"local_pickup\":false,\"cost\":\"0.00\","
        + "\"free_shipping\":true,\"free_methods\":[{\"id\":\"1\"}],\"address\":{"
        + "\"zip_code\":\"1000\",\"street_name\":\"Street\",\"street_number\":\"1\","
        + "\"floor\":\"0\",\"apartment\":\"A\",\"neighborhood\":\"District\",\"city\":\"City\","
        + "\"state\":\"State\",\"complement\":\"Door\",\"country\":\"AR\"}},"
        + "\"transactions\":{\"payments\":[{\"confirmed_amount\":\"50.00\","
        + "\"authorization_code\":\"code\",\"tip_amount\":\"0.00\",\"taxes_amount\":\"1.00\","
        + "\"payment_method\":{\"installment_amount\":\"50.00\"},\"card\":{\"id\":\"card\","
        + "\"first_six_digits\":\"123456\",\"last_four_digits\":\"1234\",\"expiration_month\":11,"
        + "\"expiration_year\":2030,\"cardholder\":{\"name\":\"Test\",\"identification\":{"
        + "\"type\":\"DNI\",\"number\":\"12345678\"}}}}],\"cash_outs\":[{\"id\":\"cash\","
        + "\"amount\":\"25.00\",\"reference_id\":\"ref\",\"status\":\"processed\","
        + "\"status_detail\":\"accredited\",\"additional_info\":{\"agency_type\":\"agency\","
        + "\"bank_service_code\":\"code\",\"external_cashier_id\":0,\"fixed_amount\":false}}]}}";
    Order order = Serializer.deserializeFromJson(Order.class, json);
    JsonObject actual = Serializer.serializeToJson(order);
    // Existing primitive legacy dimensions have default zero values; compare only API-supplied members.
    actual.getAsJsonObject("shipment").remove("width");
    actual.getAsJsonObject("shipment").remove("height");
    Assertions.assertEquals(JsonParser.parseString(json), actual);
    Assertions.assertEquals("fixed", order.getConfig().getSplitRules().getAmountType());
    Assertions.assertEquals("AR", order.getShipment().getAddress().getCountry());
    Assertions.assertEquals("12345678", order.getTransactions().getPayments().get(0)
        .getCard().getCardholder().getIdentification().getNumber());
    Assertions.assertFalse(order.getTransactions().getCashOuts().get(0).getAdditionalInfo().getFixedAmount());
  }

  @Test
  void ordinaryOrderOmitsOptionalSplitAndQrFields() {
    JsonObject body = Serializer.serializeToJson(OrderCreateRequest.builder()
        .type("online").totalAmount("500.00").build());
    Assertions.assertEquals(JsonParser.parseString("{\"type\":\"online\",\"total_amount\":\"500.00\"}"), body);
  }
}
