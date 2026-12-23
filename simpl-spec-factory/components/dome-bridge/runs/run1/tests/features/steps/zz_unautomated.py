"""Steps of the stories that are not part of this build (DOME-7 to DOME-9, DOME-20 to DOME-23)
and of the manual accessibility checks of the screens.

Their scenarios are tagged @wip and never run. The definitions only keep the suite free of
undefined steps. Loaded last, so a step another module already defines stays with that module.
"""
import re
from pathlib import Path

from behave import step, use_step_matcher
from behave.parser import parse_file
from behave.step_registry import AmbiguousStep

use_step_matcher("re")


def not_automated(context):
    raise AssertionError("not automated: the component of this story is not part of this build")


features = Path(__file__).parent.parent
for path in [features / "specified" / f"DOME-{n}.feature" for n in (7, 8, 9, 20, 21, 22, 23)] + [features / "ui_a11y.feature"]:
    feature = parse_file(str(path))
    for scenario in feature.walk_scenarios():
        for one in scenario.all_steps:
            try:
                step(re.escape(one.name))(not_automated)
            except AmbiguousStep:
                pass
