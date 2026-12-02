package com.mercadopago.client.order;

import lombok.Getter;
import lombok.Builder;

/** OrderExternalCategoryRequest fields for the Orders API. */
@Getter
@Builder
public class OrderExternalCategoryRequest {

  /** External category identifier. */
  private String id;
}
