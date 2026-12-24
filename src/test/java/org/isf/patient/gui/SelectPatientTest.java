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
package org.isf.patient.gui;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.awt.AWTEvent;
import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JTable;
import javax.swing.JTextField;

import org.isf.generaldata.GeneralData;
import org.isf.generaldata.MessageBundle;
import org.isf.menu.gui.MainMenu;
import org.isf.menu.manager.Context;
import org.isf.patient.manager.PatientBrowserManager;
import org.isf.patient.model.Patient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIf;
import org.mockito.MockedStatic;
import org.springframework.context.ApplicationContext;

/**
 * Uses the real window, never shown: a display is needed anyway to create it.
 */
@DisabledIf("isHeadless")
class SelectPatientTest {

	private final List<Patient> patients = List.of(patient(9, "Pedro", "Okot"), patient(8, "Jose", "Lopez"), patient(5, "Josefa", "Garcia"));

	private ApplicationContext previousContext;
	private boolean previousEnhancedSearch;
	private SelectPatient window;
	private JTable table;
	private JTextField searchField;
	private Patient delivered;

	static boolean isHeadless() {
		return GraphicsEnvironment.isHeadless();
	}

	@BeforeEach
	void setUp() throws Exception {
		previousContext = Context.getApplicationContext();
		previousEnhancedSearch = GeneralData.ENHANCEDSEARCH;
		GeneralData.ENHANCEDSEARCH = false;
		PatientBrowserManager manager = mock(PatientBrowserManager.class);
		when(manager.getPatientsByOneOfFieldsLike(any())).thenReturn(new ArrayList<>(patients));
		when(manager.getPatientById(anyInt())).thenAnswer(
						call -> patients.stream().filter(patient -> patient.getCode().equals(call.getArgument(0))).findFirst().orElseThrow());
		ApplicationContext context = mock(ApplicationContext.class);
		when(context.getBean(any(Class.class))).thenAnswer(call -> call.getArgument(0) == PatientBrowserManager.class ? manager : mock((Class<?>) call.getArgument(0)));
		Context.setApplicationContext(context);

		// no user is logged in: the button to insert a new patient is not needed
		try (MockedStatic<MainMenu> mainMenu = mockStatic(MainMenu.class)) {
			window = new SelectPatient((JFrame) null, (Patient) null);
		}
		window.addSelectionListener(patient -> delivered = patient);
		table = find(window, JTable.class, null);
		searchField = find(window, JTextField.class, null);
	}

	@AfterEach
	void tearDown() {
		if (window != null) {
			window.dispose();
		}
		GeneralData.ENHANCEDSEARCH = previousEnhancedSearch;
		Context.setApplicationContext(previousContext);
	}

	@Test
	void shouldNotDeliverThePreviousPatientWhenTheSearchFindsMoreThanOne() {
		table.setRowSelectionInterval(0, 0);
		assertThat(window.getPatient().getCode()).isEqualTo(9);

		type("jose");

		assertThat(table.getRowCount()).isEqualTo(2);
		assertThat(table.getSelectedRow()).isEqualTo(-1);
		assertThat(window.getPatient()).isNull();
		clickSelect();
		assertThat(delivered).isNull();
	}

	@Test
	void shouldDeliverTheHighlightedPatientAfterSearching() {
		table.setRowSelectionInterval(0, 0);
		type("jose");
		// same row as before the search, but another patient
		table.changeSelection(0, 0, false, false);

		clickSelect();

		assertThat(delivered.getCode()).isEqualTo(8);
	}

	@Test
	void shouldChooseTheOnlyPatientFound() {
		table.setRowSelectionInterval(0, 0);
		type("garcia");

		assertThat(table.getSelectedRow()).isZero();
		clickSelect();
		assertThat(delivered.getCode()).isEqualTo(5);
	}

	@Test
	void shouldNotDeliverAnybodyWhenNobodyIsFound() {
		table.setRowSelectionInterval(0, 0);
		type("zzz");

		clickSelect();

		assertThat(delivered).isNull();
	}

	@Test
	void shouldNotKeepAnotherRowHighlightedWhenAPatientIsInserted() {
		table.setRowSelectionInterval(0, 0);

		window.patientInserted(new AWTEvent(patient(10, "New", "Patient"), AWTEvent.RESERVED_ID_MAX + 1) {

			private static final long serialVersionUID = 1L;
		});

		assertThat(table.getSelectedRow()).isEqualTo(-1);
		clickSelect();
		assertThat(delivered).isNull();
	}

	/** As the real keyboard does, the listener is called before the character is added to the field. */
	private void type(String text) {
		for (char character : text.toCharArray()) {
			KeyEvent event = new KeyEvent(searchField, KeyEvent.KEY_TYPED, 0, 0, KeyEvent.VK_UNDEFINED, character);
			for (KeyListener listener : searchField.getKeyListeners()) {
				listener.keyTyped(event);
			}
			searchField.setText(searchField.getText() + character);
		}
	}

	private void clickSelect() {
		find(window, JButton.class, MessageBundle.getMessage("angal.common.select.btn")).doClick();
	}

	private static <T extends Component> T find(Container container, Class<T> type, String text) {
		for (Component component : container.getComponents()) {
			if (type.isInstance(component) && (text == null || Objects.equals(((JButton) component).getText(), text))) {
				return type.cast(component);
			}
			if (component instanceof Container child) {
				T found = find(child, type, text);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

	private static Patient patient(int code, String firstName, String secondName) {
		Patient patient = new Patient();
		patient.setCode(code);
		patient.setFirstName(firstName);
		patient.setSecondName(secondName);
		patient.setCity("");
		patient.setAddress("");
		patient.setTelephone("");
		patient.setNextKin("");
		patient.setNote("");
		patient.setSex('M');
		patient.setBirthDate(LocalDate.of(1980, 1, 1));
		return patient;
	}

}
