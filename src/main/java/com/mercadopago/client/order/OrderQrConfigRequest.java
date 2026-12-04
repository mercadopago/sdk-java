package com.mercadopago.client.order;

import com.google.gson.annotations.SerializedName;
import lombok.Builder;
import lombok.Getter;

/** Configuration for a QR order's point of sale and QR code mode. */
@Getter
@Builder
public class OrderQrConfigRequest {

  /** External identifier of the point of sale associated with this order. */
  @SerializedName("external_pos_id")
  private String externalPosId;

  /** QR mode: static, dynamic, or hybrid. Defaults to static when omitted by the API. */
  private String mode;
}
