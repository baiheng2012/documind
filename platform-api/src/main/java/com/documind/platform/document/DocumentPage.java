package com.documind.platform.document;

import java.util.List;

/** One page of documents. */
public record DocumentPage(List<DocumentResponse> items, int page, int size, long totalElements) {
}
