-- Q7, E7: the trace of the request that created a task, so post-commit calls stay in the same trace.
ALTER TABLE task ADD COLUMN trace_id VARCHAR(32);
