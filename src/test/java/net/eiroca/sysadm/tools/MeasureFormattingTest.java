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

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.eiroca.ext.library.gson.SimpleGson;
import net.eiroca.library.sysadm.monitoring.sdk.MeasureFields;

class MeasureFormattingTest {

  @Test
  void formatsMeasureIntoInfluxLine() {
    final String jsonText = "{\"@timestamp\":\"2025-06-11T12:50:32.235+02:00\",\"group\":\"grp\",\"host\":\"1.2.3.4\",\"metric\":\"Metrics\",\"source\":\"eSysAdmServer\",\"split\":\"true\",\"splitGroup\":\"Applicativi\",\"splitName\":\"KPI1\",\"value\":0.0}";
    final SimpleGson j = new SimpleGson(jsonText);
    final JsonObject json = j.getRoot();
    final StringBuffer row = new StringBuffer(256);
    final String source = MeasureFormattingTest.getIt(json, MeasureFields.FLD_SOURCE, true, false);
    final String group = MeasureFormattingTest.getIt(json, MeasureFields.FLD_GROUP, true, false);
    final String metric = MeasureFormattingTest.getIt(json, MeasureFields.FLD_METRIC, true, false);
    MeasureFormattingTest.append(row, source, '.');
    MeasureFormattingTest.append(row, group, '.');
    MeasureFormattingTest.append(row, metric, (char)0);
    final String split = MeasureFormattingTest.getIt(json, MeasureFields.FLD_SPLIT, false, true);
    if ((split != null) && "true".equals(split)) {
      final String splitGroup = MeasureFormattingTest.getIt(json, MeasureFields.FLD_SPLIT_GROUP, true, true);
      final String splitValue = MeasureFormattingTest.getIt(json, MeasureFields.FLD_SPLIT_NAME, false, false);
      row.append(',');
      MeasureFormattingTest.append(row, splitGroup, '=');
      row.append('"');
      MeasureFormattingTest.append(row, splitValue, (char)0);
      row.append('"');
    }
    final String host = MeasureFormattingTest.getIt(json, MeasureFields.FLD_HOST, false, false);
    if (host != null) {
      row.append(',');
      row.append("hostname=");
      row.append('"');
      row.append(host);
      row.append('"');
    }

    row.append(' ');
    row.append("gauge,");
    MeasureFormattingTest.appendDouble(row, json, MeasureFields.FLD_VALUE);
    row.append(' ');

    Assertions.assertEquals("eSysAdmServer.grp.Metrics,applicativi=\"KPI1\",hostname=\"1.2.3.4\" gauge,0.0 ", row.toString());
  }

  static final private String getIt(final JsonObject json, final String field, final boolean removeSpaces, final boolean lower) {
    final JsonElement elem = json.get(field);
    String result = (elem != null) ? elem.getAsString() : null;
    if (result != null) {
      if (removeSpaces) {
        result = result.replace(' ', '_');
      }
      if (lower) {
        result = result.toLowerCase();
      }
    }

    return result;
  }

  static final private void append(final StringBuffer row, final String field, final char sep) {
    if (field != null) {
      row.append(field);
      if (sep != 0) {
        row.append(sep);
      }
    }
  }

  static final private void appendDouble(final StringBuffer row, final JsonObject json, final String field) {
    final JsonElement elem = json.get(field);
    if (elem != null) {
      row.append(elem.getAsDouble());
    }
  }
}
