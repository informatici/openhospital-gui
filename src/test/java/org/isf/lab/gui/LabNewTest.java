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
package org.isf.lab.gui;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.awt.Component;
import java.awt.Container;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.event.EventListenerList;

import org.isf.exa.manager.ExamRowBrowsingManager;
import org.isf.exa.model.Exam;
import org.isf.exa.model.ExamRow;
import org.isf.exatype.model.ExamType;
import org.isf.generaldata.GeneralData;
import org.isf.lab.manager.LabManager;
import org.isf.lab.model.Laboratory;
import org.isf.lab.model.LaboratoryRow;
import org.isf.utils.jobjects.MessageDialog;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;

/**
 * Uses the real code of the window without calling its constructor, that needs a display and shows the window.
 */
class LabNewTest {

	private final LabManager labManager = mock(LabManager.class);
	private final ExamRowBrowsingManager examRowManager = mock(ExamRowBrowsingManager.class);
	private final List<Laboratory> examItems = new ArrayList<>();
	private final List<List<LaboratoryRow>> examResults = new ArrayList<>();
	private LabNew window;
	private JTable table;
	private JPanel results;

	private String previousLanguage;

	@BeforeEach
	void setUp() throws Exception {
		previousLanguage = GeneralData.LANGUAGE;
		GeneralData.LANGUAGE = "en";
		when(labManager.getMaterialKey(any())).thenReturn("angal.lab.blood");

		window = mock(LabNew.class, CALLS_REAL_METHODS);
		doNothing().when(window).dispose();
		set("labManager", labManager);
		set("examRowBrowsingManager", examRowManager);
		set("examItems", examItems);
		set("examResults", examResults);
		set("exaArray", new ArrayList<Exam>());
		set("matList", List.of("Blood"));
		set("labListener", new EventListenerList());
		set("examClasses", new Object[] { Exam.class, String.class });
		set("examColumnNames", new String[] { "EXAM", "RESULT" });
		set("examColumnWidth", new int[] { 200, 150 });
		set("examResizable", new boolean[] { true, false });
		call("getJTableExams");
		call("getJPanelEast");
		call("getJPanelNorth");
		call("getJPanelSouth");
		table = (JTable) get("jTableExams");
		results = (JPanel) get("jPanelResults");
	}

	@AfterEach
	void tearDown() {
		GeneralData.LANGUAGE = previousLanguage;
	}

	@Test
	void shouldShowTheDefaultResultThatIsNotInTheList() throws Exception {
		add(exam("01", 1, ">=12 (NORMAL)", "6 - 12", "< 6"));

		assertThat(options()).containsExactly(">=12 (NORMAL)", "6 - 12", "< 6");
		assertShownAndSaved(">=12 (NORMAL)");
	}

	@Test
	void shouldNotChangeTheListThatContainsTheDefaultResult() throws Exception {
		add(exam("01", 1, "NEGATIVE", "+", "NEGATIVE", "++"));

		assertThat(options()).containsExactly("+", "NEGATIVE", "++");
		assertShownAndSaved("NEGATIVE");
	}

	@Test
	void shouldSaveTheChosenResult() throws Exception {
		add(exam("01", 1, "< 1.2", "1.2 - 5", "<1.2"));

		combo().setSelectedItem("1.2 - 5");

		assertShownAndSaved("1.2 - 5");
	}

	@Test
	void shouldShowTheResultOfEachExamWhenTheRowChanges() throws Exception {
		add(exam("01", 1, "NEGATIVE", "+", "++"));
		add(exam("02", 1, "NORMAL", "HIGH", "LOW"));
		combo().setSelectedItem("LOW");

		table.setRowSelectionInterval(0, 0);
		assertThat(combo().getSelectedItem()).isEqualTo("NEGATIVE");

		table.setRowSelectionInterval(1, 1);
		assertThat(options()).containsExactly("NORMAL", "HIGH", "LOW");
		assertThat(combo().getSelectedItem()).isEqualTo("LOW");
		combo().setSelectedItem("NORMAL");

		table.setRowSelectionInterval(0, 0);
		assertThat(combo().getSelectedItem()).isEqualTo("NEGATIVE");
		ok();
		assertThat(examItems).extracting(Laboratory::getResult).containsExactly("NEGATIVE", "NORMAL");
	}

	@Test
	void shouldAskForTheResultWhenThereIsNoDefault() throws Exception {
		add(exam("01", 1, "", "A", "B"));
		assertThat(options()).containsExactly(" ", "A", "B");
		assertThat(combo().getSelectedItem()).isEqualTo(" ");
		assertNotSaved();

		combo().setSelectedItem("B");
		assertShownAndSaved("B");
	}

	@Test
	void shouldNotSaveTheBlankResultChosenAgain() throws Exception {
		add(exam("01", 1, "", "A", "B"));
		combo().setSelectedItem("B");

		combo().setSelectedItem(" ");

		assertNotSaved();
	}

	@Test
	void shouldShowTheDefaultResultOfAnExamWithoutList() throws Exception {
		add(exam("01", 1, "NEGATIVE"));

		assertThat(((JLabel) results.getComponent(0)).getText()).isEqualTo("NEGATIVE");
		ok();
		assertThat(examItems.get(0).getResult()).isEqualTo("NEGATIVE");
	}

	@Test
	void shouldShowAndSaveTheTypedResult() throws Exception {
		add(exam("01", 3, "10"));
		JTextField field = (JTextField) results.getComponent(0);
		assertThat(field.getText()).isEqualTo("10");

		field.setText("12.5");

		ok();
		assertThat(examItems.get(0).getResult()).isEqualTo("12.5");
	}

	@Test
	void shouldKeepTheMultipleResultsWhenTheRowChanges() throws Exception {
		add(exam("01", 2, "", "A", "B", "C"));
		box("B").doClick();
		box("C").doClick();
		box("C").doClick();
		add(exam("02", 2, "", "A", "B"));
		assertThat(checked()).isEmpty();
		box("A").doClick();

		table.setRowSelectionInterval(0, 0);

		assertThat(checked()).containsExactly("B");
		ok();
		assertThat(examResults.get(0)).extracting(LaboratoryRow::getDescription).containsExactly("B");
		assertThat(examResults.get(1)).extracting(LaboratoryRow::getDescription).containsExactly("A");
	}

	@Test
	void shouldRemoveTheMultipleResultsOfTheRemovedExam() throws Exception {
		add(exam("01", 2, "", "A", "B"));
		box("A").doClick();
		add(exam("02", 2, "", "A", "B"));
		box("B").doClick();

		table.setRowSelectionInterval(0, 0);
		((JButton) get("jButtonRemoveItem")).doClick();
		table.setRowSelectionInterval(0, 0);

		assertThat(checked()).containsExactly("B");
		ok();
		assertThat(examResults).hasSameSizeAs(examItems);
	}

	/** Presses the button that adds an exam and chooses the exam. */
	private void add(Exam exam) throws Exception {
		try (MockedConstruction<JDialog> dialog = mockConstruction(JDialog.class);
						MockedConstruction<ExamPicker> picker = mockConstruction(ExamPicker.class,
										(mock, context) -> when(mock.getAllSelectedObject()).thenReturn(List.of(exam)))) {
			((JButton) get("jButtonAddExam")).doClick();
		}
	}

	private Exam exam(String code, int procedure, String defaultResult, String... rows) throws Exception {
		Exam exam = new Exam(code, "Exam " + code, new ExamType("T", "Type"), procedure, defaultResult);
		when(examRowManager.getExamRowByExamCode(code)).thenReturn(Stream.of(rows).map(row -> new ExamRow(exam, row)).toList());
		return exam;
	}

	private void ok() throws Exception {
		((JButton) get("jButtonOK")).doClick();
		verify(labManager).newLaboratory2(examItems, examResults);
	}

	private void assertShownAndSaved(String result) throws Exception {
		assertThat(combo().getSelectedItem()).isEqualTo(result);
		ok();
		assertThat(examItems.get(0).getResult()).isEqualTo(result);
	}

	private void assertNotSaved() throws Exception {
		try (MockedStatic<MessageDialog> dialog = mockStatic(MessageDialog.class)) {
			((JButton) get("jButtonOK")).doClick();
			dialog.verify(() -> MessageDialog.error(any(Component.class), anyString()));
		}
		verify(labManager, never()).newLaboratory2(anyList(), anyList());
	}

	@SuppressWarnings("unchecked")
	private JComboBox<String> combo() {
		return (JComboBox<String>) results.getComponent(0);
	}

	private List<String> options() {
		List<String> options = new ArrayList<>();
		for (int i = 0; i < combo().getItemCount(); i++) {
			options.add(combo().getItemAt(i));
		}
		return options;
	}

	private JCheckBox box(String text) {
		return boxes(results).filter(box -> box.getText().equals(text)).findFirst().orElseThrow();
	}

	private List<String> checked() {
		return boxes(results).filter(JCheckBox::isSelected).map(JCheckBox::getText).toList();
	}

	private static Stream<JCheckBox> boxes(Container container) {
		return Stream.of(container.getComponents())
						.flatMap(child -> child instanceof JCheckBox box ? Stream.of(box) : boxes((Container) child));
	}

	private Object call(String name) throws Exception {
		Method method = LabNew.class.getDeclaredMethod(name);
		method.setAccessible(true);
		return method.invoke(window);
	}

	private Object get(String name) throws Exception {
		return field(name).get(window);
	}

	private void set(String name, Object value) throws Exception {
		field(name).set(window, value);
	}

	private static Field field(String name) throws Exception {
		Field field = LabNew.class.getDeclaredField(name);
		field.setAccessible(true);
		return field;
	}

}
