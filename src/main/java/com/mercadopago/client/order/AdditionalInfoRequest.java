package com.mercadopago.client.order;

import lombok.Builder;
import lombok.Getter;

/**
 * Request object containing supplementary information for an order. Provides extra context
 * about the payer, shipment, platform, and travel details to improve fraud prevention
 * and payment approval rates.
 */
@Getter
@Builder
public class AdditionalInfoRequest {
    /** Additional payer details such as authentication type and registration date. */
    private final PayerInfo payer;

    /** Additional shipment details such as express shipping and local pickup flags. */
    private final ShipmentInfo shipment;

    /** Platform-level information including seller data and shipment tracking. */
    private final PlatformInfo platform;

    /** Travel-related information including passenger and route details. */
    private final TravelInfo travel;

    /** Wallet Connect payment facilitator's sub-merchant information. */
    @com.google.gson.annotations.SerializedName("sub_merchant")
    private final OrderSubMerchantRequest subMerchant;

    /** Accepts the public Wallet Connect sub-merchant DTO in the order builder. */
    public static class AdditionalInfoRequestBuilder {
        public AdditionalInfoRequestBuilder subMerchant(
                com.mercadopago.client.order.OrderSubMerchantRequest merchant) {
            this.subMerchant = merchant == null ? null : OrderSubMerchantRequest.builder()
                    .id(merchant.getId())
                    .mcc(merchant.getMcc())
                    .country(merchant.getCountry())
                    .addressDoorNumber(merchant.getAddressDoorNumber())
                    .zip(merchant.getZip())
                    .documentNumber(merchant.getDocumentNumber())
                    .city(merchant.getCity())
                    .addressStreet(merchant.getAddressStreet())
                    .legalName(merchant.getLegalName())
                    .regionCodeIso(merchant.getRegionCodeIso())
                    .regionCode(merchant.getRegionCode())
                    .documentType(merchant.getDocumentType())
                    .phone(merchant.getPhone())
                    .url(merchant.getUrl())
                    .build();
            return this;
        }
    }

    /** Wallet Connect payment facilitator sub-merchant details. */
    @Getter
    @Builder
    public static class OrderSubMerchantRequest {
        private final String id;
        private final String mcc;
        private final String country;
        @com.google.gson.annotations.SerializedName("address_door_number")
        private final Integer addressDoorNumber;
        private final String zip;
        @com.google.gson.annotations.SerializedName("document_number")
        private final String documentNumber;
        private final String city;
        @com.google.gson.annotations.SerializedName("address_street")
        private final String addressStreet;
        @com.google.gson.annotations.SerializedName("legal_name")
        private final String legalName;
        @com.google.gson.annotations.SerializedName("region_code_iso")
        private final String regionCodeIso;
        @com.google.gson.annotations.SerializedName("region_code")
        private final String regionCode;
        @com.google.gson.annotations.SerializedName("document_type")
        private final String documentType;
        private final String phone;
        private final String url;
    }
}

