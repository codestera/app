package com.fgc.app.catalog.web;

import java.util.List;

public record ShelvesResponse(List<String> books, List<String> gadgets, List<String> giftCards) {
}
