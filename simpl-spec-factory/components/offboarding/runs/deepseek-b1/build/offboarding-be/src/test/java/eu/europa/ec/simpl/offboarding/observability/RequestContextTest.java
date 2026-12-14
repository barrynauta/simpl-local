package eu.europa.ec.simpl.offboarding.observability;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RequestContextTest {

    @Test
    void startsEmpty() {
        RequestContext ctx = new RequestContext();
        assertThat(ctx.correlationId()).isNull();
        assertThat(ctx.traceId()).isNull();
        assertThat(ctx.spanId()).isNull();
        assertThat(ctx.traceparent()).isNull();
        assertThat(ctx.tracestate()).isNull();
        assertThat(ctx.operatorToken()).isNull();
        assertThat(ctx.operatorId()).isNull();
    }

    @Test
    void holdsAndReturnsEachField() {
        RequestContext ctx = new RequestContext();
        ctx.correlationId("c1");
        ctx.traceId("t1");
        ctx.spanId("s1");
        ctx.traceparent("tp");
        ctx.tracestate("ts");
        ctx.operatorToken("token");
        ctx.operatorId("op");

        assertThat(ctx.correlationId()).isEqualTo("c1");
        assertThat(ctx.traceId()).isEqualTo("t1");
        assertThat(ctx.spanId()).isEqualTo("s1");
        assertThat(ctx.traceparent()).isEqualTo("tp");
        assertThat(ctx.tracestate()).isEqualTo("ts");
        assertThat(ctx.operatorToken()).isEqualTo("token");
        assertThat(ctx.operatorId()).isEqualTo("op");
    }

    @Test
    void clearRemovesAllValues() {
        RequestContext ctx = new RequestContext();
        ctx.correlationId("c1");
        ctx.traceId("t1");
        ctx.spanId("s1");
        ctx.traceparent("tp");
        ctx.tracestate("ts");
        ctx.operatorToken("token");
        ctx.operatorId("op");

        ctx.clear();

        assertThat(ctx.correlationId()).isNull();
        assertThat(ctx.traceId()).isNull();
        assertThat(ctx.spanId()).isNull();
        assertThat(ctx.traceparent()).isNull();
        assertThat(ctx.tracestate()).isNull();
        assertThat(ctx.operatorToken()).isNull();
        assertThat(ctx.operatorId()).isNull();
    }
}
