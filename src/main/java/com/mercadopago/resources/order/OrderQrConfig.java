package com.mercadopago.resources.order;

import lombok.Getter;

/** OrderQrConfig fields for the Orders API. */
@Getter
public class OrderQrConfig {

  /** External point-of-sale identifier. */
  private String externalPosId;

  /** QR code mode. */
  private String mode;
}
