package hexlet.code.service;

import hexlet.code.model.Url;
import hexlet.code.model.UrlCheck;
import hexlet.code.model.UrlWithLastCheck;
import hexlet.code.repository.UrlCheckRepository;
import hexlet.code.repository.UrlRepository;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class UrlService {
    private final UrlRepository urlRepository;

    private final UrlCheckRepository urlCheckRepository;

    public UrlService(UrlRepository urlRepository, UrlCheckRepository urlCheckRepository) {
        this.urlRepository = urlRepository;
        this.urlCheckRepository = urlCheckRepository;
    }

    public List<UrlWithLastCheck> findAllWithLastCheck() {
        Map<Long, UrlCheck> latestChecks = urlCheckRepository.findLatestByUrlIds().stream()
                .collect(Collectors.toMap(UrlCheck::urlId, Function.identity()));
        return urlRepository.findAll().stream()
                .map(url -> new UrlWithLastCheck(url, latestChecks.get(url.id())))
                .toList();
    }
}
