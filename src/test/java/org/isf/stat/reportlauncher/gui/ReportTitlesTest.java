/*
 * Open Hospital (www.open-hospital.org)
 * Copyright © 2006-2026 Informatici Senza Frontiere (info@informaticisenzafrontiere.org)
 *
 * Open Hospital is a free and open source software for healthcare data management.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * https://www.gnu.org/licenses/gpl-3.0-standalone.html
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package org.isf.stat.reportlauncher.gui;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import java.util.List;
import java.util.stream.Stream;

import org.isf.stat.dto.ReportLauncherDto;
import org.isf.stat.manager.JasperReportsManager;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

/**
 * {@link ReportLauncher} finds the report to run by its title: two reports with the same title are listed twice, but both entries run the same one.
 */
class ReportTitlesTest {

	private final JasperReportsManager jasperReportsManager = new JasperReportsManager(null, null, null);

	@TestFactory
	Stream<DynamicTest> reportTitlesShouldBeUnique() {
		return Stream.of("en", "am_ET", "ar", "de", "es", "fr", "it", "sq", "sv_SE", "zh_CN")
			.map(language -> dynamicTest(language, () -> assertReportTitlesAreUnique(language)));
	}

	private void assertReportTitlesAreUnique(String language) {
		// given / when
		List<ReportLauncherDto> reports = jasperReportsManager.getReportsList(language);

		// then
		assertThat(reports)
			.extracting(ReportLauncherDto::getFileName)
			.contains("hmis033_weekly_epid_surv_over_5", "hmis033_weekly_epid_surv_under_5");
		assertThat(reports)
			.extracting(ReportLauncherDto::getTitle)
			.doesNotHaveDuplicates();
	}
}
