package com.example.airwatchum.ai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class IssueClassifierTest {

    @Test
    public void acceptsEveryKnownLabel() {
        for (String type : IssueClassifier.ISSUE_TYPES) {
            assertEquals(type, IssueClassifier.parseLabel(type));
        }
    }

    @Test
    public void cleansUpFormatting() {
        assertEquals("leak", IssueClassifier.parseLabel(" Leak.\n"));
        assertEquals("broken_light", IssueClassifier.parseLabel("**Broken light**"));
    }

    @Test
    public void rejectsUnknownReplies() {
        assertNull(IssueClassifier.parseLabel(null));
        assertNull(IssueClassifier.parseLabel(""));
        assertNull(IssueClassifier.parseLabel("There is no leak here"));
    }
}
