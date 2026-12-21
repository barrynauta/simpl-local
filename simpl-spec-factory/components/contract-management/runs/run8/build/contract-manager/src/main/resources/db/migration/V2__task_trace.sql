-- The trace of the request that created a background task (Q7): its outgoing calls continue that trace.
alter table background_task add column trace_parent varchar(64);
