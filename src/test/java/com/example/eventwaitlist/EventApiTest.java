package com.example.eventwaitlist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class EventApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void 행사를_생성하면_200과_이름이_돌아온다() throws Exception {
        mockMvc.perform(post("/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test Event\",\"capacity\":3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Test Event"))
                .andExpect(jsonPath("$.capacity").value(3));
    }

    @Test
    void 행사_이름이_비어있으면_400과_메시지가_돌아온다() throws Exception {
        mockMvc.perform(post("/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"capacity\":3}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("행사 이름을 입력해주세요"));
    }

    @Test
    void 정원이_0이면_400과_메시지가_돌아온다() throws Exception {
        mockMvc.perform(post("/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test Event\",\"capacity\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("정원은 1명 이상이어야 해요"));
    }

    private int createEvent(int capacity) throws Exception {
        String json = mockMvc.perform(post("/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Rule Test\",\"capacity\":" + capacity + "}"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.id");
    }

    private String body(String name, String email) {
        return "{\"name\":\"" + name + "\",\"email\":\"" + email + "\"}";
    }

    private void join(int id, String name, String email) throws Exception {
        mockMvc.perform(post("/events/" + id + "/join")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body(name, email)));
    }

    private void cancel(int id, String email) throws Exception {
        mockMvc.perform(post("/events/" + id + "/cancel")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body("x", email)));
    }

    @Test
    void 정원이_차면_다음_신청자는_대기자가_된다() throws Exception {
        int id = createEvent(1);
        join(id, "Alice", "alice@x.com");
        join(id, "Bob", "bob@x.com");

        mockMvc.perform(get("/events/" + id))
                .andExpect(jsonPath("$.participants[0].name").value("Alice"))
                .andExpect(jsonPath("$.waitlist[0].name").value("Bob"));
    }

    @Test
    void 참가자가_취소하면_대기자가_참가자로_올라간다() throws Exception {
        int id = createEvent(1);
        join(id, "Alice", "alice@x.com");
        join(id, "Bob", "bob@x.com");
        cancel(id, "alice@x.com");

        mockMvc.perform(get("/events/" + id))
                .andExpect(jsonPath("$.participants[0].name").value("Bob"))
                .andExpect(jsonPath("$.waitlist").isEmpty());
    }

    @Test
    void 같은_이메일로_두_번_신청하면_이미_신청했다는_메시지가_나온다() throws Exception {
        int id = createEvent(2);
        join(id, "Alice", "alice@x.com");

        mockMvc.perform(post("/events/" + id + "/join")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("Alice", "alice@x.com")))
                .andExpect(jsonPath("$.message").value("이미 신청했어요"));
    }

    @Test
    void 행사를_삭제하면_204가_나오고_다시_조회하면_404가_나온다() throws Exception {
        int id = createEvent(2);

        mockMvc.perform(delete("/events/" + id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/events/" + id))
                .andExpect(status().isNotFound());
    }

    @Test
    void 없는_행사를_삭제하면_404와_메시지가_돌아온다() throws Exception {
        mockMvc.perform(delete("/events/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("행사가 없어요"));
    }

    @Test
    void 이름이_같아도_이메일이_다르면_둘_다_신청된다() throws Exception {
        int id = createEvent(2);
        join(id, "김민수", "a@x.com");
        join(id, "김민수", "b@x.com");

        mockMvc.perform(get("/events/" + id))
                .andExpect(jsonPath("$.participants.length()").value(2))
                .andExpect(jsonPath("$.participants[0].name").value("김민수"))
                .andExpect(jsonPath("$.participants[1].name").value("김민수"));
    }

    @Test
    void 이메일의_공백과_대소문자가_달라도_중복으로_막힌다() throws Exception {
        int id = createEvent(2);
        join(id, "Alice", "alice@x.com");

        mockMvc.perform(post("/events/" + id + "/join")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("Alice2", "  ALICE@X.com  ")))
                .andExpect(jsonPath("$.message").value("이미 신청했어요"));

        mockMvc.perform(get("/events/" + id))
                .andExpect(jsonPath("$.participants.length()").value(1));
    }

    @Test
    void 이메일_형식이_틀리면_400과_메시지가_돌아온다() throws Exception {
        int id = createEvent(2);

        mockMvc.perform(post("/events/" + id + "/join")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("Alice", "abc")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("이메일 형식이 올바르지 않아요"));
    }

    @Test
    void 이메일_대소문자가_달라도_취소되고_대기자가_올라간다() throws Exception {
        int id = createEvent(1);
        join(id, "Alice", "alice@x.com");
        join(id, "Bob", "bob@x.com");
        cancel(id, "  ALICE@X.COM ");

        mockMvc.perform(get("/events/" + id))
                .andExpect(jsonPath("$.participants[0].name").value("Bob"))
                .andExpect(jsonPath("$.waitlist").isEmpty());
    }

    @Test
    void 동시에_50명이_신청해도_정원_10명을_넘지_않는다() throws Exception {
        int id = createEvent(10);
        int threadCount = 50;

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch ready = new CountDownLatch(threadCount);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threadCount);

        for (int i = 0; i < threadCount; i++) {
            final int n = i;
            executor.submit(() -> {
                try {
                    ready.countDown();
                    start.await();
                    join(id, "user" + n, "user" + n + "@x.com");
                } catch (Exception e) {
                    System.out.println("요청 실패: " + e.getMessage());
                } finally {
                    done.countDown();
                }
            });
        }

        ready.await();
        long begin = System.nanoTime();
        start.countDown();
        done.await(30, TimeUnit.SECONDS);
        long elapsedMs = (System.nanoTime() - begin) / 1_000_000;
        executor.shutdown();

        String json = mockMvc.perform(get("/events/" + id))
                .andReturn().getResponse().getContentAsString();
        int participants = JsonPath.read(json, "$.participants.length()");
        int waitlist = JsonPath.read(json, "$.waitlist.length()");
        System.out.println("참가자=" + participants + ", 대기자=" + waitlist
                + ", 걸린시간=" + elapsedMs + "ms");

        assertEquals(10, participants);
        assertEquals(40, waitlist);
    }

    @Test
    void 같은_이메일로_동시에_20번_신청해도_한_명만_등록된다() throws Exception {
        int id = createEvent(10);
        int threadCount = 20;

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch ready = new CountDownLatch(threadCount);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threadCount);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    ready.countDown();
                    start.await();
                    join(id, "Alice", "alice@x.com");
                } catch (Exception e) {
                    System.out.println("요청 실패: " + e.getMessage());
                } finally {
                    done.countDown();
                }
            });
        }

        ready.await();
        start.countDown();
        done.await(30, TimeUnit.SECONDS);
        executor.shutdown();

        String json = mockMvc.perform(get("/events/" + id))
                .andReturn().getResponse().getContentAsString();
        int participants = JsonPath.read(json, "$.participants.length()");
        int waitlist = JsonPath.read(json, "$.waitlist.length()");
        System.out.println("참가자=" + participants + ", 대기자=" + waitlist);

        assertEquals(1, participants);
        assertEquals(0, waitlist);
    }
}