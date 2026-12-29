package com.cssd.his;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MockHisAdapterTest {
    private final MockHisAdapter adapter = new MockHisAdapter();

    @Test
    void searchPatientsReturnsDemoRowsWhenKeywordBlank() {
        List<Map<String, Object>> rows = adapter.searchPatients(" ");
        assertEquals(2, rows.size());
    }

    @Test
    void searchPatientsFiltersByInpatientNo() {
        List<Map<String, Object>> rows = adapter.searchPatients("ZY10001");
        assertEquals(1, rows.size());
        assertEquals("演示患者甲", rows.get(0).get("patientName"));
    }

    @Test
    void pushBindReturnsMockAck() {
        Map<String, Object> ack = adapter.pushBind("PK-001", "E20260922001", Map.of("patientNo", "ZY10001"));
        assertEquals(true, ack.get("ok"));
        assertEquals(true, ack.get("mock"));
        assertTrue(String.valueOf(ack.get("barcode")).contains("PK-001"));
    }
}
