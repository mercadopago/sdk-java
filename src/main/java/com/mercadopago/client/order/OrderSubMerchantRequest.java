package com.mercadopago.client.order;

import com.google.gson.annotations.SerializedName;
import lombok.Builder;
import lombok.Getter;

/** Sub-merchant details for a Wallet Connect payment facilitator order. */
@Getter
@Builder
public class OrderSubMerchantRequest {

  /** Code of the sub-merchant. */
  private final String id;

  /** Merchant Category Code (MCC). */
  private final String mcc;

  /** Country where the sub-merchant is located. */
  private final String country;

  /** Street number of the sub-merchant's address. */
  @SerializedName("address_door_number")
  private final Integer addressDoorNumber;

  /** Postal code of the sub-merchant's address. */
  private final String zip;

  /** CPF or CNPJ of the sub-merchant. */
  @SerializedName("document_number")
  private final String documentNumber;

  /** City where the sub-merchant is located. */
  private final String city;

  /** Street where the sub-merchant is located. */
  @SerializedName("address_street")
  private final String addressStreet;

  /** Registered legal name of the sub-merchant. */
  @SerializedName("legal_name")
  private final String legalName;

  /** State in ISO 3166-2 format. */
  @SerializedName("region_code_iso")
  private final String regionCodeIso;

  /** Country code of the sub-merchant. */
  @SerializedName("region_code")
  private final String regionCode;

  /** CPF or CNPJ document type. */
  @SerializedName("document_type")
  private final String documentType;

  /** Phone number of the sub-merchant. */
  private final String phone;

  /** URL of the payment facilitator. */
  private final String url;
}
