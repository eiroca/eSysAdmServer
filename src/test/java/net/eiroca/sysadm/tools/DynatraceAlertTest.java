/**
 *
 * Copyright (C) 1999-2026 Enrico Croce - AGPL >= 3.0
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU Affero General Public License as published by the Free Software Foundation, either version 3
 * of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without
 * even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License along with this program.
 * If not, see <http://www.gnu.org/licenses/>.
 *
 **/
package net.eiroca.sysadm.tools;

import java.io.StringWriter;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import freemarker.template.Configuration;
import freemarker.template.Template;
import net.eiroca.library.system.LibFile;
import net.eiroca.sysadm.tools.sysadmserver.event.Alert;
import net.eiroca.sysadm.tools.sysadmserver.event.AlertState;
import net.eiroca.sysadm.tools.sysadmserver.event.EventSeverity;

class DynatraceAlertTest {

  @Test
  void parsesDynatraceAlertIntoAlerts() throws Exception {
    final String input = LibFile.readString("data/dynatrace_alert1.json");
    final ObjectMapper mapper = new ObjectMapper();
    final Map<String, Object> data = mapper.readValue(input, Map.class);

    final Configuration cfg = new Configuration(Configuration.VERSION_2_3_34);

    final String srcName = "dynatrace_format.ftl";
    final String dstName = "log_output.ftl";
    final String srcTemplateStr = LibFile.readString("config/templates/" + srcName);
    final String dstTemplateStr = LibFile.readString("config/templates/" + dstName);
    final Template srcTml = new Template(srcName, srcTemplateStr, cfg);
    final Template dstTml = new Template(dstName, dstTemplateStr, cfg);

    final StringWriter out = new StringWriter();
    srcTml.process(data, out);
    final String outStr = out.toString();

    final List<Alert> alerts = new ArrayList<>();
    final JsonObject json = JsonParser.parseString(outStr).getAsJsonObject();
    DynatraceAlertTest.defaultAlert(alerts, json);

    Assertions.assertFalse(alerts.isEmpty());
    for (final Alert alert : alerts) {
      final Map<String, Object> alertData = mapper.readValue(alert.toString(), Map.class);
      final StringWriter dstOut = new StringWriter();
      dstTml.process(alertData, dstOut);
      Assertions.assertNotNull(dstOut.toString());
    }
  }

  private static final String[] METADATA = {
      "application", "module", "component", "host"
  };

  static void defaultAlert(final List<Alert> alerts, final JsonObject json) {
    Alert alert = null;
    final JsonElement events = json.get("events");
    if (events != null) {
      final JsonArray entries = events.getAsJsonArray();
      for (int i = 0; i < entries.size(); i++) {
        final JsonObject event = entries.get(i).getAsJsonObject().getAsJsonObject("event");
        final Date start = DynatraceAlertTest.getDate(event, "start", null);
        final Date end = DynatraceAlertTest.getDate(event, "end", null);
        final String id = DynatraceAlertTest.get(event, "id", null);
        final String message = DynatraceAlertTest.get(event, "message", null);
        final String severity = DynatraceAlertTest.get(event, "severity", "SEVERE");
        alert = DynatraceAlertTest.build(id, start, end, message, severity);
        alert.state = AlertState.NEW;
        if (end != null) {
          alert.state = AlertState.CLOSED;
        }
        for (final String key : DynatraceAlertTest.METADATA) {
          final String val = DynatraceAlertTest.get(event, key, null);
          if (val != null) {
            alert.tags.put(key, val);
          }
        }
        alerts.add(alert);
      }
    }
  }

  private static Alert build(final String id, final Date start, final Date end, final String message, final String severity) {
    final Alert alert = new Alert();
    if (id != null) {
      alert.id = id;
    }
    alert.start = start;
    alert.end = end;
    alert.message = message;
    try {
      alert.severity = severity != null ? EventSeverity.valueOf(severity) : EventSeverity.SEVERE;
    }
    catch (final IllegalArgumentException e) {
      alert.severity = EventSeverity.WARN;
    }
    return alert;
  }

  private static final String get(final JsonElement event, final String name, final String def) {
    final JsonObject o = event.getAsJsonObject();
    final JsonElement kv = (o != null) ? o.get(name) : null;
    return (kv != null) ? kv.getAsString() : def;
  }

  private static final Date getDate(final JsonElement event, final String name, final Date def) {
    final SimpleDateFormat ISO8601_1 = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX");
    final SimpleDateFormat ISO8601_2 = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXX");
    Date result = def;
    final JsonObject o = event.getAsJsonObject();
    final JsonElement kv = (o != null) ? o.get(name) : null;

    if (kv != null) {
      final String val = kv.getAsString();
      if (val != null) {
        try {
          result = ISO8601_1.parse(val);
        }
        catch (final ParseException e1) {
          try {
            result = ISO8601_2.parse(val);
          }
          catch (final ParseException e2) {
            try {
              long ts = Long.parseLong(val);
              if (ts < 1000000000000L) {
                ts = ts * 1000;
              }
              result = new Date(ts);
            }
            catch (final NumberFormatException e3) {
              // ignore
            }
          }
        }
      }
    }
    return result;
  }
}
