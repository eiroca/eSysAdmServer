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
package net.eiroca.sysadm.tools.sysadmserver.exporter.alert;

import java.util.Properties;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import net.eiroca.library.config.parameter.BooleanParameter;
import net.eiroca.library.config.parameter.IntegerParameter;
import net.eiroca.library.config.parameter.PasswordParameter;
import net.eiroca.library.config.parameter.StringParameter;
import net.eiroca.library.core.Helper;
import net.eiroca.library.core.LibStr;
import net.eiroca.sysadm.tools.sysadmserver.event.Alert;
import net.eiroca.sysadm.tools.sysadmserver.exporter.GenericExporter;
import net.eiroca.sysadm.tools.sysadmserver.handler.AlertHandlerContext;
import net.eiroca.sysadm.tools.sysadmserver.manager.CollectorManager;

public class MailAlertExporter extends GenericAlertExporter {

  private static final String MAIL_FROM = "From:";
  private static final String MAIL_TO = "TO:";
  private static final String MAIL_CC = "CC:";
  private static final String MAIL_BCC = "BCC:";
  private static final String MAIL_SUBJECT = "Subject:";
  private static final String BODY_MARKER = "---- BODY ----";

  public static final String ID = "mail".toLowerCase();

  protected static transient StringParameter _mailHost = new StringParameter(GenericExporter.config, "host", "localhost");
  protected static transient IntegerParameter _mailPort = new IntegerParameter(GenericExporter.config, "port", 25);
  protected static transient BooleanParameter _mailTLS = new BooleanParameter(GenericExporter.config, "tls", false);
  protected static transient PasswordParameter _mailPassword = new PasswordParameter(GenericExporter.config, "password", null);

  public String config_host;
  public Integer config_port;
  public String config_password;
  public Boolean config_tls;

  public MailAlertExporter(final String prefix) {
    super(prefix);
  }

  @Override
  public String getId() {
    return MailAlertExporter.ID;
  }

  @Override
  public void setup(final AlertHandlerContext context) throws Exception {
    super.setup(context);
  }

  public class DynamicAuthenticator extends Authenticator {

    private String username;
    private String password;

    public void setCredentials(final String username, final String password) {
      this.username = username;
      this.password = password;
    }

    @Override
    protected PasswordAuthentication getPasswordAuthentication() {
      return new PasswordAuthentication(username, password);
    }

  }

  @Override
  public void process(final Alert a) {
    String msg = getTextFromAlert(a);
    CollectorManager.logger.debug("alert mail()");
    final String[] lines = Helper.split(msg, false);
    String mailFrom = null, mailTO = null, mailCC = null, mailBCC = null, mailSubject = "Alert notification: " + a.id;
    for (final String line : lines) {
      if (LibStr.isEmptyOrNull(line)) {
        break;
      }
      if (line.startsWith(MailAlertExporter.MAIL_FROM)) {
        mailFrom = line.substring(MailAlertExporter.MAIL_FROM.length()).trim();
      }
      else if (line.startsWith(MailAlertExporter.MAIL_TO)) {
        mailTO = line.substring(MailAlertExporter.MAIL_TO.length()).trim();
      }
      else if (line.startsWith(MailAlertExporter.MAIL_CC)) {
        mailCC = line.substring(MailAlertExporter.MAIL_CC.length()).trim();
      }
      else if (line.startsWith(MailAlertExporter.MAIL_BCC)) {
        mailBCC = line.substring(MailAlertExporter.MAIL_BCC.length()).trim();
      }
      else if (line.startsWith(MailAlertExporter.MAIL_SUBJECT)) {
        mailSubject = line.substring(MailAlertExporter.MAIL_SUBJECT.length()).trim();
      }
    }
    int body_start = msg.indexOf(MailAlertExporter.BODY_MARKER);
    if (body_start > 0) {
      body_start += MailAlertExporter.BODY_MARKER.length();
      msg = msg.substring(body_start).trim();
    }
    if (LibStr.isEmptyOrNull(mailFrom) || LibStr.isEmptyOrNull(mailTO)) {
      CollectorManager.logger.warn("Invalid From or TO in mail notification to " + config_host);
      return;
    }
    final Properties props = new Properties();
    props.put("mail.smtp.auth", (config_password != null) ? "true" : "false");
    props.put("mail.smtp.starttls.enable", config_tls);
    props.put("mail.smtp.host", config_host);
    props.put("mail.smtp.port", config_port);
    final DynamicAuthenticator auth = new DynamicAuthenticator();
    if (config_password != null) {
      auth.setCredentials(mailFrom, config_password);
    }
    final Session session = Session.getInstance(props, auth);
    try {
      // 4. Construct the email message
      final Message message = new MimeMessage(session);
      message.setFrom(new InternetAddress(mailFrom));
      message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(mailTO));
      if (LibStr.isNotEmptyOrNull(mailCC)) {
        message.setRecipients(Message.RecipientType.CC, InternetAddress.parse(mailCC));
      }
      if (LibStr.isNotEmptyOrNull(mailBCC)) {
        message.setRecipients(Message.RecipientType.BCC, InternetAddress.parse(mailBCC));
      }
      message.setSubject(mailSubject);
      message.setText(msg);
      CollectorManager.logger.debug("Sending mail to " + config_host + " Alert ID: " + a.id);
      Transport.send(message);
      CollectorManager.logger.info("Sent mail to " + config_host);
    }
    catch (final MessagingException e) {
      CollectorManager.logger.warn("Failed to sent mail to " + config_host);
      CollectorManager.logger.debug("Failed to sent mail to " + config_host, e);
    }
  }

}
