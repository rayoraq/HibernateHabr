package ru.habr.hibernate.example.scheduler;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.habr.hibernate.example.dto.ParsedPublicationDto;
import ru.habr.hibernate.example.parser.HabrParser;
import ru.habr.hibernate.example.service.HabrSyncService;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SyncSchedulerTest {

    private static final long INITIAL_DELAY = 0L;
    private static final long PERIOD = 10L;
    private static final TimeUnit PERIOD_UNIT = TimeUnit.SECONDS;
    private static final long FAST_PERIOD_MS = 50L;
    private static final long MEDIUM_PERIOD_MS = 100L;
    private static final long AWAIT_SECONDS = 5L;
    private static final long STOP_TIMEOUT_SECONDS = 2L;
    private static final String TITLE = "T";
    private static final int READING_TIME = 1;
    private static final int VIEWS = 1;
    private static final String PREVIEW = "p";
    private static final String IMAGE = "img";
    private static final String URL = "https://habr.com/ru/articles/1/";
    private static final String AUTHOR_NICKNAME = "ivan";
    private static final String AUTHOR_NAME = "Иван";
    private static final int AUTHOR_FOLLOWERS = 1;
    private static final int EXPECTED_RUNS = 3;
    private static final int EXPECTED_SAVES_AFTER_FAILURE = 2;
    private static final long MIN_GAP_MS = 80L;

    @Mock private HabrParser parser;
    @Mock private HabrSyncService syncService;
    @Mock private ScheduledExecutorService fakeExecutor;

    private SyncScheduler realScheduler;

    @AfterEach
    void tearDown() {
        if (realScheduler != null) {
            realScheduler.stop(STOP_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        }
    }

    private List<ParsedPublicationDto> oneArticle() {
        return List.of(new ParsedPublicationDto(
            TITLE,
            LocalDateTime.now(),
            READING_TIME, VIEWS,
            PREVIEW,
            IMAGE,
            URL,
            new ParsedPublicationDto.ParsedAuthorDto(
                AUTHOR_NICKNAME,
                AUTHOR_NAME,
                null,
                AUTHOR_FOLLOWERS),
            List.of()));
    }

    @Test
    void givenConfiguredScheduler_whenStart_thenRegistersTaskWithFixedDelay() {
        SyncScheduler scheduler = new SyncScheduler(
            fakeExecutor, () -> {
        },
            INITIAL_DELAY,
            PERIOD,
            PERIOD_UNIT);

        scheduler.start();

        verify(fakeExecutor).scheduleWithFixedDelay(
            any(Runnable.class),
            eq(INITIAL_DELAY),
            eq(PERIOD),
            eq(PERIOD_UNIT));
    }

    @Test
    void givenRealExecutor_whenStart_thenTaskRepeatsAfterInterval() throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(EXPECTED_RUNS);
        List<Long> startTimes = Collections.synchronizedList(new ArrayList<>());

        realScheduler = new SyncScheduler(
            () -> {
                startTimes.add(System.nanoTime());
                latch.countDown();
            }, INITIAL_DELAY,
            MEDIUM_PERIOD_MS,
            TimeUnit.MILLISECONDS);
        realScheduler.start();

        assertThat(latch.await(AWAIT_SECONDS, TimeUnit.SECONDS))
            .as("за %d с задача должна выполниться %d раза", AWAIT_SECONDS, EXPECTED_RUNS)
            .isTrue();

        assertThat(startTimes).hasSizeGreaterThanOrEqualTo(EXPECTED_RUNS);

        for (int i = 1; i < EXPECTED_RUNS; i++) {
            long gapMs = TimeUnit.NANOSECONDS.toMillis(startTimes.get(i) - startTimes.get(i - 1));
            assertThat(gapMs)
                .as("интервал между запусками %d мс, ожидалось ~%d", gapMs, MEDIUM_PERIOD_MS)
                .isGreaterThanOrEqualTo(MIN_GAP_MS);
        }
    }

    @Test
    void givenFailingTask_whenWrapperRuns_thenExceptionIsSwallowed() {
        Runnable failing = () -> {
            throw new IllegalStateException("parser down");
        };
        SyncScheduler scheduler = new SyncScheduler(
            fakeExecutor,
            failing,
            INITIAL_DELAY,
            PERIOD,
            PERIOD_UNIT);
        scheduler.start();

        ArgumentCaptor<Runnable> captor = ArgumentCaptor.forClass(Runnable.class);
        verify(fakeExecutor).scheduleWithFixedDelay(captor.capture(), anyLong(), anyLong(), any());

        assertThatCode(() -> captor.getValue().run()).doesNotThrowAnyException();
        assertThatCode(() -> captor.getValue().run()).doesNotThrowAnyException();
    }

    @Test
    void givenParserFailsFirstCycle_whenSchedulerRuns_thenNextCyclesStillCallService() throws InterruptedException {
        AtomicInteger calls = new AtomicInteger();
        when(parser.parseArticles()).thenAnswer(inv -> {
            if (calls.incrementAndGet() == 1) {
                throw new RuntimeException("habr.com недоступен");
            }
            return oneArticle();
        });
        CountDownLatch savedTwice = new CountDownLatch(EXPECTED_SAVES_AFTER_FAILURE);
        doAnswer(inv -> {
            savedTwice.countDown();
            return null;
        })
            .when(syncService).saveOrUpdateArticles(any());

        realScheduler = new SyncScheduler(
            new SyncJob(parser, syncService),
            INITIAL_DELAY,
            FAST_PERIOD_MS,
            TimeUnit.MILLISECONDS);
        realScheduler.start();

        assertThat(savedTwice.await(AWAIT_SECONDS, TimeUnit.SECONDS))
            .as("после сбоя планировщик обязан продолжить")
            .isTrue();
        verify(parser, atLeast(EXPECTED_RUNS)).parseArticles();
    }

    @Test
    void givenDatabaseFailsFirstCycle_whenSchedulerRuns_thenNextCyclesSucceed()
        throws InterruptedException {
        when(parser.parseArticles()).thenReturn(oneArticle());
        CountDownLatch savedOk = new CountDownLatch(EXPECTED_SAVES_AFTER_FAILURE);
        doThrow(new RuntimeException("БД недоступна"))
            .doAnswer(inv -> {
                savedOk.countDown();
                return null;
            })
            .when(syncService)
            .saveOrUpdateArticles(any());

        realScheduler = new SyncScheduler(
            new SyncJob(parser, syncService),
            INITIAL_DELAY,
            FAST_PERIOD_MS,
            TimeUnit.MILLISECONDS);
        realScheduler.start();

        assertThat(savedOk.await(AWAIT_SECONDS, TimeUnit.SECONDS))
            .as("сервис должен восстановиться после сбоя БД")
            .isTrue();
    }
}