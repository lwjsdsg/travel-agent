package com.travel.aligo.infrastructure.external.search;

import java.util.List;

public interface WebSearchService {
    List<SearchResult> search(String query);
}