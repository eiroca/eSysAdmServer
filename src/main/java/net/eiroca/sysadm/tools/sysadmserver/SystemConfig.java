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
package net.eiroca.sysadm.tools.sysadmserver;

import java.nio.file.Path;
import java.util.Properties;
import net.eiroca.library.config.parameter.BooleanParameter;
import net.eiroca.library.config.parameter.HostnameParameter;
import net.eiroca.library.config.parameter.IntegerParameter;
import net.eiroca.library.config.parameter.LocalPathGetter;
import net.eiroca.library.config.parameter.LocalPathParameter;
import net.eiroca.library.config.parameter.PathParameter;
import net.eiroca.library.config.parameter.StringParameter;
import net.eiroca.library.system.ContextParameters;

public final class SystemConfig {

  public static final String ME = "eSysAdmServer";

  public static final String METRIC_EXPORTER_PREFIX = "exporter.";

  protected static final String VAR_PREFIX = null;
  protected static final ContextParameters config = new ContextParameters();

  public static Path configPath = null;

  public static final LocalPathGetter pathGetter = () -> SystemConfig.configPath;

  // Global
  protected static PathParameter _lockfile = new LocalPathParameter(SystemConfig.config, "lockfile", SystemConfig.ME + ".lock", SystemConfig.pathGetter);
  protected static StringParameter _hostname = new HostnameParameter(SystemConfig.config, "hostname", "localhost");
  protected static BooleanParameter _dryrun = new BooleanParameter(SystemConfig.config, "dryrun", false);
  // Scheduler
  protected static IntegerParameter _schedulerWorkers = new IntegerParameter(SystemConfig.config, "scheduler.workers", 4);
  // Collector
  protected static BooleanParameter _collector_enabled = new BooleanParameter(SystemConfig.config, "collector.enabled", true);
  protected static IntegerParameter _collector_port = new IntegerParameter(SystemConfig.config, "collector.port", 1972);
  // HostGroup
  protected static PathParameter _hostgroup_path = new LocalPathParameter(SystemConfig.config, "hostgroups.path", "hostgroups.config", SystemConfig.pathGetter);
  protected static StringParameter _hostgroup_tag_prefix = new StringParameter(SystemConfig.config, "hostgroups.tag-prefix", "#");
  // KeyStore
  protected static PathParameter _keystore_path = new LocalPathParameter(SystemConfig.config, "keystore.path", "keystore.config", SystemConfig.pathGetter);
  // Alias
  protected static PathParameter _alias_path = new LocalPathParameter(SystemConfig.config, "alias.path", "alias.config", SystemConfig.pathGetter);
  // Rule Engine
  protected static PathParameter _rule_engine_path = new LocalPathParameter(SystemConfig.config, "rule-engine.path", "rule-engine.config", SystemConfig.pathGetter);
  // User Roles
  protected static PathParameter _user_roles_path = new LocalPathParameter(SystemConfig.config, "user-roles.path", "roles", SystemConfig.pathGetter);
  protected static StringParameter _user_roles_default = new StringParameter(SystemConfig.config, "user-roles.default", "guest");
  protected static PathParameter _user_roles_mapping_path = new LocalPathParameter(SystemConfig.config, "user-roles.mapping.path", "user-role.mapping", SystemConfig.pathGetter);
  // Monitors
  protected static PathParameter _monitors_path = new LocalPathParameter(SystemConfig.config, "monitors.path", "monitors", SystemConfig.pathGetter);
  protected static PathParameter _monitors_default_path = new LocalPathParameter(SystemConfig.config, "monitors.default.path", "monitor-default.config", SystemConfig.pathGetter);
  // Consumers
  protected static IntegerParameter _consumers_sleeptime = new IntegerParameter(SystemConfig.config, "consumers.sleeptime", 10);
  // Traces
  protected static PathParameter _trace_rules_path = new LocalPathParameter(SystemConfig.config, "trace-rules.path", "traces", SystemConfig.pathGetter);
  // Tasks
  protected static PathParameter _task_rules_path = new LocalPathParameter(SystemConfig.config, "task-rules.path", "tasks", SystemConfig.pathGetter);

  public Path lockfile;
  public String hostname;
  public boolean dryrun;
  public int scheduler_workers;
  public boolean collector_enabled;
  public int collector_port;
  public Path hostgroups_path;
  public String hostgroups_tag_prefix;
  public Path keystore_path;
  public Path alias_path;
  public Path rule_engine_path;
  public Path user_roles_path;
  public Path user_roles_mapping_path;
  public Path trace_rules_path;
  public Path task_rules_path;
  public String user_roles_default;
  public Path monitors_path;
  public Path monitors_default_path;
  public int consumers_sleeptime;

  public SystemConfig() {
  }

  public void setup(final Properties params) throws Exception {
    SystemConfig.config.loadConfig(params, null);
    SystemConfig.config.saveConfig(this, SystemConfig.VAR_PREFIX, true, true);
  }

}
