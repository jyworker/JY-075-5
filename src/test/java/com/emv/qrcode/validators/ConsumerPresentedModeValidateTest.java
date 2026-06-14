/*
 * Copyright 2019 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.emv.qrcode.validators;

import static org.hamcrest.CoreMatchers.equalTo;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;

import org.junit.jupiter.api.Test;

import com.emv.qrcode.core.model.cpm.BERTLBinary;
import com.emv.qrcode.decoder.cpm.DecoderCpm;
import com.emv.qrcode.model.cpm.ApplicationTemplate;
import com.emv.qrcode.model.cpm.CommonDataTemplate;
import com.emv.qrcode.model.cpm.CommonDataTransparentTemplate;
import com.emv.qrcode.model.cpm.ConsumerPresentedMode;
import com.emv.qrcode.model.cpm.PayloadFormatIndicator;
import com.emv.qrcode.model.cpm.constants.TagTransactionProcessingCodes;

import br.com.fluentvalidator.context.ValidationResult;

// @formatter:off
public class ConsumerPresentedModeValidateTest {

  @Test
  public void testSuccessValidate() {
    final String encoded = "hQVDUFYwMWETTwegAAAAVVVVUAhQcm9kdWN0MWETTwegAAAAZmZmUAhQcm9k"
        + "dWN0MmJJWggSNFZ4kBI0WF8gDkNBUkRIT0xERVIvRU1WXy0IcnVlc2RlZW5kIZ8QBwY"
        + "BCgMAAACfJghYT9OF+iNLzJ82AgABnzcEbVjvEw==";

    final ConsumerPresentedMode consumerPresentedMode = DecoderCpm.decode(encoded, ConsumerPresentedMode.class);

    final ValidationResult validationResult = ConsumerPresentedModeValidate.validate(consumerPresentedMode);

    assertTrue(validationResult.isValid());
  }

  @Test
  public void testFailValidate() throws IOException {
    final String encoded = "hQVDUFYwMWEiTwegAAAAVVVVUAhQcm9kdWN0MV8gDE1hc3RlciBDbGFz"
      + "c2ETTwegAAAAZmZmUAhQcm9kdWN0MmJJWggSNFZ4kBI0WF8gDkNBUkRIT0xERVIvRU1WXy0IcnV"
      + "lc2RlZW5kIZ8QBwYBCgMAAACfJghYT9OF+iNLzJ82AgABnzcEbVjvEw==";

    final ConsumerPresentedMode consumerPresentedMode = DecoderCpm.decode(encoded, ConsumerPresentedMode.class);

    final ValidationResult validationResult = ConsumerPresentedModeValidate.validate(consumerPresentedMode);

    assertFalse(validationResult.isValid());
    assertThat(validationResult.getErrors(), hasSize(1));
    assertThat(validationResult.getErrors(), hasItem(hasProperty("code", equalTo("5F20"))));
    assertThat(validationResult.getErrors(), hasItem(hasProperty("message", equalTo("Duplicate definition tag on CommonDataTemplate"))));
    assertThat(validationResult.getErrors(), hasItem(hasProperty("attemptedValue", equalTo("CARDHOLDER/EMV"))));
  }

  @Test
  public void testSuccessValidateWithProgrammaticData() {
    final ConsumerPresentedMode cpm = buildValidCpm();

    final ValidationResult validationResult = ConsumerPresentedModeValidate.validate(cpm);

    assertTrue(validationResult.isValid());
  }

  @Test
  public void testSuccessValidateWithMinimalData() {
    final ConsumerPresentedMode cpm = new ConsumerPresentedMode();
    cpm.setPayloadFormatIndicator(new PayloadFormatIndicator());

    final ApplicationTemplate appTemplate = new ApplicationTemplate();
    appTemplate.setApplicationDefinitionFileName("A0000000555555");
    cpm.addApplicationTemplate(appTemplate);

    final ValidationResult validationResult = ConsumerPresentedModeValidate.validate(cpm);

    assertTrue(validationResult.isValid());
  }

  @Test
  public void testSuccessValidateWithTwoApplicationTemplates() {
    final ConsumerPresentedMode cpm = new ConsumerPresentedMode();
    cpm.setPayloadFormatIndicator(new PayloadFormatIndicator());

    final ApplicationTemplate app1 = new ApplicationTemplate();
    app1.setApplicationDefinitionFileName("A0000000555555");
    app1.setApplicationLabel("Product1");
    cpm.addApplicationTemplate(app1);

    final ApplicationTemplate app2 = new ApplicationTemplate();
    app2.setApplicationDefinitionFileName("A0000000666666");
    app2.setApplicationLabel("Product2");
    cpm.addApplicationTemplate(app2);

    final ValidationResult validationResult = ConsumerPresentedModeValidate.validate(cpm);

    assertTrue(validationResult.isValid());
  }

  @Test
  public void testFailValidateWhenPayloadFormatIndicatorIsNull() {
    final ConsumerPresentedMode cpm = new ConsumerPresentedMode();
    cpm.setPayloadFormatIndicator(null);

    final ApplicationTemplate appTemplate = new ApplicationTemplate();
    appTemplate.setApplicationDefinitionFileName("A0000000555555");
    cpm.addApplicationTemplate(appTemplate);

    final ValidationResult validationResult = ConsumerPresentedModeValidate.validate(cpm);

    assertFalse(validationResult.isValid());
    assertThat(validationResult.getErrors(), hasItem(hasProperty("message", equalTo("PayloadFormatIndicator must be present"))));
  }

  @Test
  public void testFailValidateWhenPayloadFormatIndicatorValueIsInvalid() {
    final ConsumerPresentedMode cpm = new ConsumerPresentedMode();

    final PayloadFormatIndicator pfi = new PayloadFormatIndicator();
    pfi.setValue("INVALID");
    cpm.setPayloadFormatIndicator(pfi);

    final ApplicationTemplate appTemplate = new ApplicationTemplate();
    appTemplate.setApplicationDefinitionFileName("A0000000555555");
    cpm.addApplicationTemplate(appTemplate);

    final ValidationResult validationResult = ConsumerPresentedModeValidate.validate(cpm);

    assertFalse(validationResult.isValid());
    assertThat(validationResult.getErrors(), hasItem(hasProperty("message", equalTo("PayloadFormatIndicator value must be equal 'CPV01'"))));
  }

  @Test
  public void testFailValidateWhenApplicationTemplateIsEmpty() {
    final ConsumerPresentedMode cpm = new ConsumerPresentedMode();
    cpm.setPayloadFormatIndicator(new PayloadFormatIndicator());

    final ValidationResult validationResult = ConsumerPresentedModeValidate.validate(cpm);

    assertFalse(validationResult.isValid());
    assertThat(validationResult.getErrors(), hasItem(hasProperty("message", equalTo("ApplicationTemplate must be present"))));
  }

  @Test
  public void testFailValidateWhenApplicationTemplateExceedsMaxSize() {
    final ConsumerPresentedMode cpm = new ConsumerPresentedMode();
    cpm.setPayloadFormatIndicator(new PayloadFormatIndicator());

    final ApplicationTemplate app1 = new ApplicationTemplate();
    app1.setApplicationDefinitionFileName("A0000000555555");
    cpm.addApplicationTemplate(app1);

    final ApplicationTemplate app2 = new ApplicationTemplate();
    app2.setApplicationDefinitionFileName("A0000000666666");
    cpm.addApplicationTemplate(app2);

    final ApplicationTemplate app3 = new ApplicationTemplate();
    app3.setApplicationDefinitionFileName("A0000000777777");
    cpm.addApplicationTemplate(app3);

    final ValidationResult validationResult = ConsumerPresentedModeValidate.validate(cpm);

    assertFalse(validationResult.isValid());
    assertThat(validationResult.getErrors(), hasItem(hasProperty("message", equalTo("ApplicationTemplate list size must be between one and two"))));
  }

  @Test
  public void testFailValidateWhenApplicationTemplateHasEmptyBerTlvField() {
    final ConsumerPresentedMode cpm = new ConsumerPresentedMode();
    cpm.setPayloadFormatIndicator(new PayloadFormatIndicator());

    final ApplicationTemplate appTemplate = new ApplicationTemplate();
    appTemplate.addAdditionalData(new BERTLBinary(TagTransactionProcessingCodes.ID_APPLICATION_DEFINITION_FILE_NAME, ""));
    cpm.addApplicationTemplate(appTemplate);

    final ValidationResult validationResult = ConsumerPresentedModeValidate.validate(cpm);

    assertFalse(validationResult.isValid());
    assertThat(validationResult.getErrors(), hasItem(hasProperty("message", equalTo("BER-TLV field format is invalid: empty value found in ApplicationTemplate"))));
  }

  @Test
  public void testFailValidateWhenCommonDataTemplateHasEmptyBerTlvField() {
    final ConsumerPresentedMode cpm = new ConsumerPresentedMode();
    cpm.setPayloadFormatIndicator(new PayloadFormatIndicator());

    final ApplicationTemplate appTemplate = new ApplicationTemplate();
    appTemplate.setApplicationDefinitionFileName("A0000000555555");
    cpm.addApplicationTemplate(appTemplate);

    final CommonDataTemplate cdt = new CommonDataTemplate();
    cdt.addAdditionalData(new BERTLBinary(TagTransactionProcessingCodes.ID_APPLICATION_DEFINITION_FILE_NAME, ""));
    cpm.setCommonDataTemplate(cdt);

    final ValidationResult validationResult = ConsumerPresentedModeValidate.validate(cpm);

    assertFalse(validationResult.isValid());
    assertThat(validationResult.getErrors(), hasItem(hasProperty("message", equalTo("BER-TLV field format is invalid: empty value found in CommonDataTemplate"))));
  }

  @Test
  public void testFailValidateWhenApplicationDefinitionFileNameExceedsMaxLength() {
    final ConsumerPresentedMode cpm = new ConsumerPresentedMode();
    cpm.setPayloadFormatIndicator(new PayloadFormatIndicator());

    final ApplicationTemplate appTemplate = new ApplicationTemplate();
    appTemplate.setApplicationDefinitionFileName("A00000005555556666667777778899AABB");
    cpm.addApplicationTemplate(appTemplate);

    final ValidationResult validationResult = ConsumerPresentedModeValidate.validate(cpm);

    assertFalse(validationResult.isValid());
    assertThat(validationResult.getErrors(), hasItem(hasProperty("message", equalTo("ApplicationDefinitionFileName value size must be between five and sixteen"))));
  }

  private ConsumerPresentedMode buildValidCpm() {
    final ConsumerPresentedMode cpm = new ConsumerPresentedMode();
    cpm.setPayloadFormatIndicator(new PayloadFormatIndicator());

    final ApplicationTemplate appTemplate = new ApplicationTemplate();
    appTemplate.setApplicationDefinitionFileName("A0000000555555");
    appTemplate.setApplicationLabel("Product1");
    cpm.addApplicationTemplate(appTemplate);

    final CommonDataTransparentTemplate cdtTransparent = new CommonDataTransparentTemplate();
    cdtTransparent.setIssuerApplicationData("06010A03000000");
    cdtTransparent.setApplicationCryptogram("584FD385FA234BCC");
    cdtTransparent.setApplicationTransactionCounter("0001");
    cdtTransparent.setUnpredictableNumber("6D58EF13");

    final CommonDataTemplate cdt = new CommonDataTemplate();
    cdt.setApplicationPAN("1234567890123458");
    cdt.setCardholderName("CARDHOLDER/EMV");
    cdt.setLanguagePreference("ruesdeen");
    cdt.setCommonDataTransparentTemplate(cdtTransparent);
    cpm.setCommonDataTemplate(cdt);

    return cpm;
  }

}
// @formatter:on
