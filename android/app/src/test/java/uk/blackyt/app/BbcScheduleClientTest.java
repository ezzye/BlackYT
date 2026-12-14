// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import android.os.Looper;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import okhttp3.Interceptor;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.Response;

import okhttp3.ResponseBody;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;
import static uk.blackyt.app.BbcScheduleTest.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
public class BbcScheduleClientTest {
    private OkHttpClient client;

    private BbcScheduleClient feed(Interceptor handler) {
        client = new OkHttpClient.Builder().addInterceptor(handler).build();
        return new BbcScheduleClient(XTRA,client);
    }

    @After public void close() {
        if (client != null) {
            client.dispatcher().cancelAll();
            client.dispatcher().executorService().shutdownNow();
        }
    }

    private Response response(Request request, int code, String payload) {
        return new Response.Builder().code(code).message("Test").request(request).protocol(Protocol.HTTP_1_1)
                .body(ResponseBody.create(payload,MediaType.get("application/json"))).build();
    }

    private Response day(Request request) throws IOException {
        try {
            LocalDate date = LocalDate.parse(request.url().pathSegments().get(4));
            return response(request,200,json(target(date)));
        } catch (Exception invalid) { throw new IOException(invalid); }
    }

    private void await() throws Exception {
        for (int i=0;i<400;i++) {
            shadowOf(Looper.getMainLooper()).idle();
            if (client.dispatcher().runningCallsCount()==0) {
                shadowOf(Looper.getMainLooper()).idle();
                if (client.dispatcher().runningCallsCount()==0) return;
            }
            Thread.sleep(10);
        }
        fail("Schedule did not finish");
    }

    @Test public void fetchesOnlyRequestedStationAndDatesAndReusesCachedDays() throws Exception {
        List<Request> requests = new ArrayList<>();
        BbcScheduleClient api = feed(chain -> {
            requests.add(chain.request());
            return day(chain.request());
        });
        assertTrue(requests.isEmpty());
        AtomicInteger count = new AtomicInteger();
        BbcScheduleClient.Listener record = (entries,days,failed) -> {
            assertFalse(failed);
            assertEquals(entries.size(),days);
            count.set(days);
        };
        api.load(DAY,false,record);
        await();
        assertEquals(1,count.get());
        assertEquals(1,requests.size());
        api.load(DAY,true,record);
        await();
        assertEquals(7,count.get());
        api.load(DAY.plusDays(3),false,record);
        await();
        assertEquals(1,count.get());
        assertEquals(7,requests.size());
        for (int i=0;i<7;i++) {
            Request r = requests.get(i);
            assertEquals("https://rms.api.bbc.co.uk/v2/broadcasts/schedules/bbc_1xtra/"+DAY.plusDays(i),r.url().toString());
            assertNull(r.url().query());
            assertEquals("application/json",r.header("Accept"));
            assertNull(r.header("Authorization"));
            assertNull(r.header("Cookie"));
            assertEquals("GET",r.method());
        }
    }

    @Test public void errorsKeepPartialDaysAndRetryOnlyMissingDates() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        BbcScheduleClient api = feed(chain -> {
            if (calls.incrementAndGet()==3) throw new IOException("Offline");
            return day(chain.request());
        });
        AtomicInteger days = new AtomicInteger();
        api.load(DAY,true,(list,n,error) -> {
            assertTrue(error);
            assertEquals(2,list.size());
            days.set(n);
        });
        await();
        assertEquals(2,days.get());
        assertEquals(3,calls.get());
        api.load(DAY,true,(list,n,error) -> { assertFalse(error); days.set(n); });
        await();
        assertEquals(7,days.get());
        assertEquals(8,calls.get());
    }

    @Test public void badResponsesAreRetryableAndEmptyDaysAreDistinctFromFailures() throws Exception {
        AtomicInteger attempt = new AtomicInteger();
        BbcScheduleClient api = feed(chain -> {
            switch (attempt.incrementAndGet()) {
                case 1: return response(chain.request(),503,"unavailable");
                case 2: return response(chain.request(),200,"<html>oops</html>");
                case 3: return response(chain.request(),302,"moved");
                case 4: return response(chain.request(),200,new String(new char[BbcSchedule.MAX_BYTES+1]));
                case 5: return response(chain.request(),404,"no day");
                case 6: return response(chain.request(),200,"{\"data\":[]}");
                default: return day(chain.request());
            }
        });
        for (int n=1;n<=7;n++) {
            AtomicReference<Boolean> error = new AtomicReference<>();
            AtomicInteger entries = new AtomicInteger();
            api.load(DAY,false,(list,count,failed) -> { error.set(failed); entries.set(list.size()); });
            await();
            assertEquals(Boolean.valueOf(n<=4),error.get());
            assertEquals(n==7 ? 1 : 0,entries.get());
        }
    }

    @Test public void changingDateOrClosingPreventsOldResultsAndFurtherWeekRequests() throws Exception {
        CountDownLatch first = new CountDownLatch(1), resume = new CountDownLatch(1);
        AtomicInteger calls = new AtomicInteger(), stale = new AtomicInteger(), latest = new AtomicInteger();
        BbcScheduleClient api = feed(chain -> {
            if (calls.incrementAndGet()==1) {
                first.countDown();
                try { resume.await(4,TimeUnit.SECONDS); }
                catch (InterruptedException e) { throw new IOException(e); }
            }
            return day(chain.request());
        });
        api.load(DAY,true,(list,n,failed) -> stale.incrementAndGet());
        assertTrue(first.await(4,TimeUnit.SECONDS));
        api.load(DAY.plusDays(1),false,(list,n,failed) -> {
            assertEquals("2026-12-15T19:00:00Z",list.get(0).start.toString());
            latest.incrementAndGet();
        });
        resume.countDown();
        await();
        assertEquals(0,stale.get());
        assertEquals(1,latest.get());
        assertEquals(2,calls.get());
        api.load(DAY.plusDays(3),true,(list,n,failed) -> stale.incrementAndGet());
        api.cancel();
        await();
        assertEquals(0,stale.get());
        assertTrue(calls.get()<=3);
    }
}
