"""Per-scenario state. A new World is made before every scenario; nothing is shared between scenarios
except caches of reference data (participant type ids, MIME type ids) that are re-read on a miss."""
import time

from .domain import new_rid
from . import stubs


class World:
    def __init__(self):
        self.rid = new_rid()
        self.started = time.time()
        self.objs = {}          # alias -> last read JSON (requests, templates, mime types ...)
        self.vars = {}          # saved values
        self.rules = {}         # alias -> rule JSON (with 'name', 'id', 'templateId')
        self.templates = {}     # participant type -> template id made in this scenario
        self.current_ptype = None
        self.last_request = None
        self.resp = None
        self.mappings = []      # WireMock mapping ids of this scenario
        self.validators = {}    # validator key -> mapping ids
        self.cleanups = []      # callables, run in reverse order after the scenario
        self.mail = None
        self.logline = None
        self.marks = {}

    def current_template_id(self):
        if self.current_ptype and self.current_ptype in self.templates:
            return self.templates[self.current_ptype]
        if len(self.templates) == 1:
            return next(iter(self.templates.values()))
        raise AssertionError("no onboarding procedure template prepared in this scenario")

    def cleanup(self):
        errors = []
        for fn in reversed(self.cleanups):
            try:
                fn()
            except Exception as e:  # cleanups must all run
                errors.append(str(e))
        for mid in self.mappings:
            stubs.remove_mapping(mid)
        return errors
