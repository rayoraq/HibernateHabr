package ru.habr.hibernate.example.scheduler;

import lombok.extern.slf4j.Slf4j;
import ru.habr.hibernate.example.dto.ParsedPublicationDto;
import ru.habr.hibernate.example.parser.HabrParser;
import ru.habr.hibernate.example.service.HabrSyncService;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
public class SyncJob implements Runnable {
    private final HabrParser parser;
    private final HabrSyncService syncService;

    public SyncJob(HabrParser parser, HabrSyncService syncService) {
        this.parser = parser;
        this.syncService = syncService;
    }

    @Override
    public void run() {
        List<ParsedPublicationDto> parsed = parser.parseArticles();
        if (!parsed.isEmpty()) {
            syncService.saveOrUpdateArticles(parsed);
            log.info("[{}] Синхронизировано статей: {}", LocalDateTime.now(), parsed.size());
        } else {
            log.info("[{}] Новых данных не получено.", LocalDateTime.now());
        }
    }
}
