package com.fixie.AttendanceAPIT2;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import java.util.Map;
import com.fixie.AttendanceAPIT2.entity.Attendance;
import com.fixie.AttendanceAPIT2.repository.AttendanceRepository;
import com.fixie.AttendanceAPIT2.entity.Attendance.Status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.springframework.security.test.context.support.WithMockUser;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@AutoConfigureMockMvc
class AttendanceApit2ApplicationTests {
	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private AttendanceRepository attendanceRepository;

	// 勤怠登録API作成完了テスト
	@Test
	@WithMockUser(username = "manager", roles = { "MANAGER", "EMPLOYEE" })
	void test1() throws Exception {

		// given
		long beforeCount = attendanceRepository.count();

		Map<String, Object> attendance = Map.of(
				"employeeId", 2,
				"workDate", "2025-12-01",
				"startTime", "09:00",
				"endTime", "18:00",
				"note", "Client meeting",
				"status", Attendance.Status.PENDING,
				"rejectReason", "");

		// when - call POST /attendance
		mockMvc.perform(post("/attendance")
				.with(httpBasic("manager", "1234"))
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(attendance)))
				.andExpect(status().isCreated())

				// Match actual Postman response
				.andExpect(jsonPath("$.status").value(201))
				.andExpect(jsonPath("$.message").value("出勤登録が成功しました。"))

				// Match nested "data" fields from Postman
				.andExpect(jsonPath("$.data.社員番号").value(2))
				.andExpect(jsonPath("$.data.勤務日").value("2025-12-01"))
				.andExpect(jsonPath("$.data.出勤時間").value("09:00:00"))
				.andExpect(jsonPath("$.data.退勤時間").value("18:00:00"))
				.andExpect(jsonPath("$.data.勤務時間", containsString("9h")))
				.andExpect(jsonPath("$.data.状態").value("PENDING"))
				.andExpect(jsonPath("$.data.備考").value("Client meeting"));

		// then - verify DB record count
		long afterCount = attendanceRepository.count();
		assertEquals(beforeCount + 1, afterCount, "DB record count should increase by 1 after attendance creation");

		// Verify newly added record details
		Attendance saved = attendanceRepository.findAll()
				.stream()
				.reduce((first, second) -> second)
				.orElseThrow(() -> new AssertionError("No attendance record found after creation"));

		assertEquals("Client meeting", saved.getNote(), "Saved note should match input");
		assertEquals(Attendance.Status.PENDING, saved.getStatus(), "Saved status should be PENDING");
		assertEquals("2025-12-01", saved.getWorkDate().toString(), "Saved workDate should match input");

	}

	// 出勤登録が成功しました。備考なし
	@Test
	@WithMockUser(username = "manager", roles = { "MANAGER", "EMPLOYEE" })
	void test2() throws Exception {
		// given
		long beforeCount = attendanceRepository.count();

		Map<String, Object> attendance = Map.of(
				"employeeId", 2,
				"workDate", "2025-12-01",
				"startTime", "09:00",
				"endTime", "18:00",
				"note", "");

		// when - call POST /attendance
		mockMvc.perform(post("/attendance")
				.with(httpBasic("manager", "1234"))
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(attendance)))
				.andExpect(status().isCreated())
				// Match actual response format
				.andExpect(jsonPath("$.status").value(201))
				.andExpect(jsonPath("$.message").value("出勤登録が成功しました。"))
				// Verify nested data object
				.andExpect(jsonPath("$.data.社員番号").value(2))
				.andExpect(jsonPath("$.data.勤務日").value("2025-12-01"))
				.andExpect(jsonPath("$.data.出勤時間").value("09:00:00"))
				.andExpect(jsonPath("$.data.退勤時間").value("18:00:00"))
				.andExpect(jsonPath("$.data.勤務時間", containsString("9h")))
				.andExpect(jsonPath("$.data.状態").value("PENDING"))
				.andExpect(jsonPath("$.data.備考").value(""));

		// then - verify DB
		long afterCount = attendanceRepository.count();
		assertEquals(beforeCount + 1, afterCount, "DB record count should increase by 1 after attendance creation");

		// Verify inserted record details
		Attendance saved = attendanceRepository.findAll()
				.stream()
				.reduce((first, second) -> second)
				.orElseThrow(() -> new AssertionError("No attendance record found after creation"));

		assertEquals("", saved.getNote(), "Saved note should be empty string");
		assertEquals(Attendance.Status.PENDING, saved.getStatus(), "Saved status should be PENDING");
		assertEquals("2025-12-01", saved.getWorkDate().toString(), "Saved workDate should match input");
	}

	@Test
	@WithMockUser(username = "manager", roles = { "MANAGER" })
	void test3() throws Exception {
		Map<String, Object> invalidRequest = Map.of(
				"employeeId", "",
				"workDate", "2025-12-01",
				"startTime", "09:00",
				"endTime", "18:00",
				"note", "");

		mockMvc.perform(post("/attendance")
				.with(httpBasic("manager", "1234")) // authenticated as manager
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(invalidRequest)))
				.andExpect(status().isBadRequest()) // expect 400
				// verify JSON response fields
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.error").value("入力値が不正です"))
				.andExpect(jsonPath("$.message").value("社員番号は必須です"));
	}

	// 勤務日は必須です
	@Test
	@WithMockUser(username = "manager", roles = { "MANAGER" })
	void test4() throws Exception {
		Map<String, Object> invalidRequest = Map.of(
				"employeeId", "1",
				"workDate", "",
				"startTime", "09:00",
				"endTime", "18:00",
				"note", "");

		mockMvc.perform(post("/attendance")
				.with(httpBasic("manager", "1234")) // authenticated as manager
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(invalidRequest)))
				.andExpect(status().isBadRequest()) // expect 400
				// verify JSON response fields
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.error").value("入力値が不正です"))
				.andExpect(jsonPath("$.message").value("勤務日は必須です"));
	}

	// 出勤時間は必須です
	@Test
	@WithMockUser(username = "manager", roles = { "MANAGER" })
	void test5() throws Exception {
		Map<String, Object> invalidRequest = Map.of(
				"employeeId", "1",
				"workDate", "2025-12-01",
				"startTime", "",
				"endTime", "18:00",
				"note", "");

		mockMvc.perform(post("/attendance")
				.with(httpBasic("manager", "1234")) // authenticated as manager
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(invalidRequest)))
				.andExpect(status().isBadRequest()) // expect 400
				// verify JSON response fields
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.error").value("入力値が不正です"))
				.andExpect(jsonPath("$.message").value("出勤時間は必須です"));
	}

	// 退勤時間は必須です
	@Test
	@WithMockUser(username = "manager", roles = { "MANAGER" })
	void test6() throws Exception {
		Map<String, Object> invalidRequest = Map.of(
				"employeeId", "1",
				"workDate", "2025-12-01",
				"startTime", "09:00",
				"endTime", "",
				"note", "");

		mockMvc.perform(post("/attendance")
				.with(httpBasic("manager", "1234")) // authenticated as manager
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(invalidRequest)))
				.andExpect(status().isBadRequest()) // expect 400
				// verify JSON response fields
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.error").value("入力値が不正です"))
				.andExpect(jsonPath("$.message").value("退勤時間は必須です"));
	}

	// 退指定された社員IDが存在しません
	@Test
	@WithMockUser(username = "manager", roles = { "MANAGER" })
	void test7() throws Exception {
		Map<String, Object> invalidRequest = Map.of(
				"employeeId", "77777",
				"workDate", "2025-12-01",
				"startTime", "09:00",
				"endTime", "18:00",
				"note", "");

		mockMvc.perform(post("/attendance")
				.with(httpBasic("manager", "1234")) // authenticated as manager
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(invalidRequest)))
				.andExpect(status().isNotFound()) // expect 404
				// verify JSON response fields
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.error").value("データが見つかりません"))
				.andExpect(jsonPath("$.message").value("社員IDが存在しません: 77777"));
	}

	// 入力値が不正です
	@Test
	@WithMockUser(username = "manager", roles = { "MANAGER" })
	void test8() throws Exception {
		Map<String, Object> invalidRequest = Map.of(
				"employeeId", "1",
				"workDate", "2025A12A01",
				"startTime", "09:00",
				"endTime", "18:00",
				"note", "");

		mockMvc.perform(post("/attendance")
				.with(httpBasic("manager", "1234")) // authenticated as manager
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(invalidRequest)))
				.andExpect(status().isBadRequest()) // expect 400
				// verify JSON response fields
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.error").value("入力値が不正です"))
				.andExpect(jsonPath("$.message").value("日付フォーマットが不正です (yyyy-MM-dd)"));
	}

	// 日付フォーマットが不正です。
	@Test
	@WithMockUser(username = "manager", roles = { "MANAGER" })
	void test9() throws Exception {
		Map<String, Object> invalidRequest = Map.of(
				"employeeId", "1",
				"workDate", "2025A12A01",
				"startTime", "09:00",
				"endTime", "18:00",
				"note", "");

		mockMvc.perform(post("/attendance")
				.with(httpBasic("manager", "1234")) // authenticated as manager
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(invalidRequest)))
				.andExpect(status().isBadRequest()) // expect 400
				// verify JSON response fields
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.error").value("入力値が不正です"))
				.andExpect(jsonPath("$.message").value("日付フォーマットが不正です (yyyy-MM-dd)"));
	}

	// 勤務日は未来の日付を指定できません。
	@Test
	@WithMockUser(username = "manager", roles = { "MANAGER" })
	void test10() throws Exception {
		Map<String, Object> invalidRequest = Map.of(
				"employeeId", "1",
				"workDate", "2029-12-01",
				"startTime", "09:00",
				"endTime", "18:00",
				"note", "");

		mockMvc.perform(post("/attendance")
				.with(httpBasic("manager", "1234")) // authenticated as manager
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(invalidRequest)))
				.andExpect(status().isBadRequest()) // expect 400
				// verify JSON response fields
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.error").value("入力値が不正です"))
				.andExpect(jsonPath("$.message").value("勤務日は未来の日付を指定できません"));
	}

	// 時刻フォーマットが不正です。
	@Test
	@WithMockUser(username = "manager", roles = { "MANAGER" })
	void test11() throws Exception {
		Map<String, Object> invalidRequest = Map.of(
				"employeeId", "1",
				"workDate", "2025-12-01",
				"startTime", "09/00",
				"endTime", "18:00",
				"note", "");

		mockMvc.perform(post("/attendance")
				.with(httpBasic("manager", "1234")) // authenticated as manager
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(invalidRequest)))
				.andExpect(status().isBadRequest()) // expect 400
				// verify JSON response fields
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.error").value("入力値が不正です"))
				.andExpect(jsonPath("$.message").value("時刻フォーマットが不正です (HH:mm)"));
	}

	// 時刻フォーマットが不正です。
	@Test
	@WithMockUser(username = "manager", roles = { "MANAGER" })
	void test12() throws Exception {
		Map<String, Object> invalidRequest = Map.of(
				"employeeId", "1",
				"workDate", "2025-12-01",
				"startTime", "09:00",
				"endTime", "18/00",
				"note", "");

		mockMvc.perform(post("/attendance")
				.with(httpBasic("manager", "1234")) // authenticated as manager
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(invalidRequest)))
				.andExpect(status().isBadRequest()) // expect 400
				// verify JSON response fields
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.error").value("入力値が不正です"))
				.andExpect(jsonPath("$.message").value("時刻フォーマットが不正です (HH:mm)"));
	}

	// 出勤時間は退勤時間より前でなければなりません。
	@Test
	@WithMockUser(username = "manager", roles = { "MANAGER" })
	void test13() throws Exception {
		Map<String, Object> invalidRequest = Map.of(
				"employeeId", "1",
				"workDate", "2025-12-01",
				"startTime", "18:00",
				"endTime", "09:00",
				"note", "");

		mockMvc.perform(post("/attendance")
				.with(httpBasic("manager", "1234")) // authenticated as manager
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(invalidRequest)))
				.andExpect(status().isBadRequest()) // expect 400
				// verify JSON response fields
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.error").value("入力値が不正です"))
				.andExpect(jsonPath("$.message").value("出勤時間は退勤時間より前でなければなりません。"));
	}

	// 備考は100文字以内で入力してください
	@Test
	@WithMockUser(username = "manager", roles = { "MANAGER" })
	void test14() throws Exception {
		Map<String, Object> invalidRequest = Map.of(
				"employeeId", "1",
				"workDate", "2025-12-01",
				"startTime", "09:00",
				"endTime", "18:00",
				"note",
				"Clilent MeetingClilent MeetingClilent MeetingClilent MeetingClilent MeetingClilent MeetingClilentMeetingClilentMeetingClilent");

		mockMvc.perform(post("/attendance")
				.with(httpBasic("manager", "1234")) // authenticated as manager
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(invalidRequest)))
				.andExpect(status().isBadRequest()) // expect 400
				// verify JSON response fields
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.error").value("入力値が不正です"))
				.andExpect(jsonPath("$.message").value("備考は100文字以内で入力してください"));
	}

	// このリクエストを実行するにはログインが必要です
	@Test
	@WithMockUser(username = "manager", roles = { "MANAGER" })
	void test15() throws Exception {
		Map<String, Object> invalidRequest = Map.of(
				"employeeId", "1",
				"workDate", "2025-12-01",
				"startTime", "09:00",
				"endTime", "18:00",
				"note", "Clilent Meeting");

		mockMvc.perform(post("/attendance")
				.with(httpBasic("hr", "1234"))
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(invalidRequest)))
				.andExpect(status().isUnauthorized())
				// verify JSON response fields
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.error").value("認証が必要です"))
				.andExpect(jsonPath("$.message").value("このリクエストを実行するにはログインが必要です"));
	}

	// 承認済しました
	@Test
	@WithMockUser(username = "manager", roles = { "MANAGER" })
	void test16() throws Exception {
		// given
		long attendanceId = 3L;

		// when - call the API
		mockMvc.perform(post("/attendance/{id}/approve", attendanceId)
				.with(httpBasic("manager", "1234")) // authenticated as MANAGER
				.contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isOk())
				// Match actual response from Postman
				.andExpect(jsonPath("$.status").value(200))
				.andExpect(jsonPath("$.message").value("出勤記録を承認しました。"))
				.andExpect(jsonPath("$.data.社員番号").value(3))
				.andExpect(jsonPath("$.data.勤務日").value("2025-12-01"))
				.andExpect(jsonPath("$.data.出勤時間").value("09:00:00"))
				.andExpect(jsonPath("$.data.退勤時間").value("18:00:00"))
				.andExpect(jsonPath("$.data.勤務時間").value("9h 00m"))
				.andExpect(jsonPath("$.data.状態").value("APPROVED"))
				.andExpect(jsonPath("$.data.備考").value("Client Meeting"));

		// then - verify the database
		Attendance updated = attendanceRepository.findById(attendanceId)
				.orElseThrow(() -> new AssertionError("Attendance record not found in DB"));

		// Check that enum and values are actually updated
		assertEquals(Status.APPROVED, updated.getStatus(), "Status in DB should be APPROVED after approval");
		assertEquals("Client Meeting", updated.getNote(), "Note in DB should match the approved record");
		assertEquals("2025-12-01", updated.getWorkDate().toString(), "Work date should remain the same");

	}

	// すでに承認済み
	@Test
	void test17() throws Exception {
		long attendanceId = 3L;

		// already approved
		mockMvc.perform(post("/attendance/{id}/approve", attendanceId)
				.with(httpBasic("manager", "1234")) // same manager user
				.contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.error").value("入力値が不正です"))
				.andExpect(jsonPath("$.message").value("すでに承認済みです。"));
	}

	// 出勤記録が見つかりません
	@Test
	void test18() throws Exception {
		long attendanceId = 77777L;

		mockMvc.perform(post("/attendance/{id}/approve", attendanceId)
				.with(httpBasic("manager", "1234"))
				.contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.error").value("データが見つかりません"))
				.andExpect(jsonPath("$.message").value("出勤記録が見つかりません (ID: " + attendanceId + ")"));
	}

	// 入力形式が不正です
	@Test
	void test19() throws Exception {
		// Here we intentionally pass a non-numeric ID to trigger format error
		String invalidAttendanceId = "YYYYY"; // invalid format

		mockMvc.perform(post("/attendance/{id}/approve", invalidAttendanceId)
				.with(httpBasic("manager", "1234")) // valid manager credentials
				.contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isInternalServerError()) // expect 500 Bad Request
				.andExpect(jsonPath("$.status").value(500))
				.andExpect(jsonPath("$.error").value("サーバーエラー"))
				.andExpect(jsonPath("$.message").value("入力形式が不正です"));
	}

	// 操作を実行する権限がありません
	@Test
	void test20() throws Exception {
		long attendanceId = 3L;

		mockMvc.perform(post("/attendance/{id}/approve", attendanceId)
				.with(httpBasic("employee", "1234")) // logged in as EMPLOYEE
				.contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isForbidden()) // Expect 403 Forbidden
				.andExpect(jsonPath("$.status").value(403))
				.andExpect(jsonPath("$.error").value("アクセスが拒否されました"))
				.andExpect(jsonPath("$.message").value("この操作を実行する権限がありません"));
	}

	// リクエストを実行するにはログインが必要です
	@Test
	void test21() throws Exception {
		long attendanceId = 3L;

		// No authentication provided
		mockMvc.perform(post("/attendance/{id}/approve", attendanceId)
				.contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isUnauthorized()) // Expect 401 Unauthorized
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.error").value("認証が必要です"))
				.andExpect(jsonPath("$.message").value("このリクエストを実行するにはログインが必要です"));
	}

	// 差し戻しました
	@Test
	void test22() throws Exception {
		// given
		long attendanceId = 5L;
		String reason = "Late arrival";

		// when - call the reject API
		mockMvc.perform(post("/attendance/{id}/reject", attendanceId)
				.with(httpBasic("manager", "1234")) // authenticated as MANAGER
				.param("reason", reason)
				.contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isOk())
				// ✅ Match top-level JSON structure
				.andExpect(jsonPath("$.status").value(200))
				.andExpect(jsonPath("$.message").value("出勤記録を差し戻しました。"))
				// ✅ Match nested data fields
				.andExpect(jsonPath("$.data.社員番号").value(1))
				.andExpect(jsonPath("$.data.勤務日").value("2025-12-01"))
				.andExpect(jsonPath("$.data.出勤時間").value("09:00:00"))
				.andExpect(jsonPath("$.data.退勤時間").value("18:00:00"))
				.andExpect(jsonPath("$.data.勤務時間").value("9h 00m"))
				.andExpect(jsonPath("$.data.状態").value("REJECTED"))
				.andExpect(jsonPath("$.data.備考").value("Client Meeting"));

		// then - verify DB
		Attendance updated = attendanceRepository.findById(attendanceId)
				.orElseThrow(() -> new AssertionError("Attendance record not found in DB"));

		// ✅ Confirm DB changes
		assertEquals(Status.REJECTED, updated.getStatus(),
				"Status in DB should be REJECTED after reject API call");
		assertEquals(reason, updated.getRejectReason(),
				"Reject reason in DB should match the input reason");
		assertEquals("Client Meeting", updated.getNote(),
				"Note in DB should remain unchanged");
		assertEquals("2025-12-01", updated.getWorkDate().toString(),
				"Work date in DB should remain unchanged");
	}

	// already rejected
	@Test
	void test23() throws Exception {
		long attendanceId = 3L;
		String reason = "Late arrival";

		// already rejected
		mockMvc.perform(post("/attendance/{id}/reject", attendanceId)
				.with(httpBasic("manager", "1234"))
				.param("reason", reason)
				.contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isBadRequest()) // Expect HTTP 400
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.error").value("入力値が不正です"))
				.andExpect(jsonPath("$.message").value("すでに差し戻し済みです。"));
	}

	// 出勤記録が見つかりません。
	@Test
	void test24() throws Exception {
		long nonExistentId = 77777L;
		String reason = "Late arrival";

		mockMvc.perform(post("/attendance/{id}/reject", nonExistentId)
				.with(httpBasic("manager", "1234")) // authenticated as MANAGER
				.param("reason", reason)
				.contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isNotFound()) // Expect HTTP 404
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.error").value("データが見つかりません"))
				.andExpect(jsonPath("$.message").value("出勤記録が見つかりません (ID: " + nonExistentId + ")"));
	}

	// 入力形式が不正です
	@Test
	void test25() throws Exception {
		String invalidId = "YYYYY"; // not a number
		String reason = "Late arrival";

		mockMvc.perform(post("/attendance/{id}/reject", invalidId)
				.with(httpBasic("manager", "1234")) // authenticate as MANAGER
				.param("reason", reason)
				.contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isBadRequest()) // Expect 400 Bad Request
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.error").value("入力値が不正です"))
				.andExpect(jsonPath("$.message").value("入力形式が不正です"));
	}

	// 操作を実行するにはログインしてください
	@Test
	void test26() throws Exception {
		long attendanceId = 3L;
		String reason = "Late arrival";

		mockMvc.perform(post("/attendance/{id}/reject", attendanceId)
				.with(httpBasic("employee", "1234")) // authenticated as EMPLOYEE (not MANAGER)
				.param("reason", reason)
				.contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isForbidden()) // Expect HTTP 403 Forbidden
				.andExpect(jsonPath("$.status").value(403))
				.andExpect(jsonPath("$.error").value("アクセスが拒否されました"))
				.andExpect(jsonPath("$.message").value("この操作を実行する権限がありません"));
	}

	// リクエストを実行するにはログインが必要です
	@Test
	void test27() throws Exception {
		long attendanceId = 3L;
		String reason = "Late arrival";

		// No authentication provided
		mockMvc.perform(post("/attendance/{id}/reject", attendanceId)
				.param("reason", reason)
				.contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isUnauthorized()) // Expect 401 Unauthorized
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.error").value("認証が必要です"))
				.andExpect(jsonPath("$.message").value("このリクエストを実行するにはログインが必要です"));
	}

	// 月ごとの勤務時間合計を取得できるAPI
	@Test
	void test28() throws Exception {
		long employeeId = 6L;
		String month = "2025-12";

		mockMvc.perform(get("/attendance/summary/monthly")
				.with(httpBasic("manager", "1234")) // authenticated as MANAGER
				.param("employeeId", String.valueOf(employeeId))
				.param("month", month)
				.contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isOk()) // ✅ Expect HTTP 200 OK
				// ✅ Top-level fields
				.andExpect(jsonPath("$.status").value(200))
				.andExpect(jsonPath("$.message").value("月次サマリーの取得に成功しました。"))
				// ✅ Nested data fields
				.andExpect(jsonPath("$.data.employeeId").value(employeeId))
				.andExpect(jsonPath("$.data.month").value(month))
				.andExpect(jsonPath("$.data.totalHours").value(18.0))
				.andExpect(jsonPath("$.data.workingDays").value(2));
	}

	// 月ごとの勤務時間合計を取得できるAPI - 社員番号は必須です
	@Test
	void test29() throws Exception {
		mockMvc.perform(get("/attendance/summary/monthly")
				.param("employeeId", "")
				.param("month", "2025-12")
				.with(httpBasic("manager", "1234")) // authenticated as MANAGER
				.accept(MediaType.APPLICATION_JSON))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentType(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.error").value("入力値が不正です"))
				.andExpect(jsonPath("$.message").value("社員番号は必須です"));
	}

	// 月ごとの勤務時間合計を取得できるAPI - 社員番号は必須です
	@Test
	void test30() throws Exception {
		mockMvc.perform(get("/attendance/summary/monthly")
				.param("employeeId", "6")
				.param("month", "")
				.with(httpBasic("manager", "1234")) // authenticated as MANAGER
				.accept(MediaType.APPLICATION_JSON))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentType(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.error").value("入力値が不正です"))
				.andExpect(jsonPath("$.message").value("月は必須です / 月は 'yyyy-MM' の形式で入力してください（例: 2025-12）"));
	}

	// 存在しない社員番号を指定した場合、404エラーを返す
	@Test
	void test31() throws Exception {
		mockMvc.perform(get("/attendance/summary/monthly")
				.param("employeeId", "77777")
				.param("month", "2025-12")
				.with(httpBasic("manager", "1234")) // authenticated as MANAGER
				.accept(MediaType.APPLICATION_JSON))
				.andExpect(status().isNotFound())
				.andExpect(content().contentType(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.error").value("データが見つかりません"))
				.andExpect(jsonPath("$.message").value("社員が見つかりません。ID: 77777"));
	}

	// 社員番号の形式が不正な場合
	@Test
	void test32() throws Exception {
		mockMvc.perform(get("/attendance/summary/monthly")
				.param("employeeId", "YYYYY") // invalid format
				.param("month", "2025-12")
				.with(httpBasic("manager", "1234")) // authenticated as MANAGER
				.accept(MediaType.APPLICATION_JSON))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentType(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.error").value("不正な入力値です"))
				.andExpect(jsonPath("$.message").value("社員IDは数値で入力してください。"));
	}

	// 月の形式が不正な場合
	@Test
	void test33() throws Exception {
		mockMvc.perform(get("/attendance/summary/monthly")
				.param("employeeId", "6")
				.param("month", "2025Y12") // invalid format (should be yyyy-MM)
				.with(httpBasic("manager", "1234")) // authenticated as MANAGER
				.accept(MediaType.APPLICATION_JSON))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentType(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.error").value("入力値が不正です"))
				.andExpect(jsonPath("$.message").value("月は 'yyyy-MM' の形式で入力してください（例: 2025-12）"));
	}

	//
	@Test
	void test34() throws Exception {
		mockMvc.perform(get("/attendance")
				.with(httpBasic("manager", "1234")) // authenticated as MANAGER
				.param("employeeId", "6")
				.param("department", "IT")
				.param("workDate", "2025-12")
				.param("page", "0")
				.param("size", "5")
				.contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isOk())
				// Top-level fields
				.andExpect(jsonPath("$.status").value(200))
				.andExpect(jsonPath("$.message").value("勤怠記録の取得に成功しました。"))
				// Data array
				.andExpect(jsonPath("$.data").isArray())
				.andExpect(jsonPath("$.data.length()").value(2))
				// First record
				.andExpect(jsonPath("$.data[0].社員番号").value(6))
				.andExpect(jsonPath("$.data[0].勤務日").value("2025-12-01"))
				.andExpect(jsonPath("$.data[0].出勤時間").value("09:00:00"))
				.andExpect(jsonPath("$.data[0].退勤時間").value("18:00:00"))
				.andExpect(jsonPath("$.data[0].勤務時間").value("9h 00m"))
				.andExpect(jsonPath("$.data[0].状態").value("PENDING"))
				.andExpect(jsonPath("$.data[0].備考").value("Client Meeting"))
				// Second record
				.andExpect(jsonPath("$.data[1].社員番号").value(6))
				.andExpect(jsonPath("$.data[1].勤務日").value("2025-12-02"))
				.andExpect(jsonPath("$.data[1].出勤時間").value("09:00:00"))
				.andExpect(jsonPath("$.data[1].退勤時間").value("18:00:00"))
				.andExpect(jsonPath("$.data[1].勤務時間").value("9h 00m"))
				.andExpect(jsonPath("$.data[1].状態").value("PENDING"))
				.andExpect(jsonPath("$.data[1].備考").value("Client Meeting"));
	}

	// 認証済み社員IDで勤怠情報を検索した場合
	@Test
	void test35() throws Exception {
		mockMvc.perform(get("/attendance")
				.with(httpBasic("manager", "1234")) // authenticated as MANAGER
				.param("employeeId", "1")
				.param("page", "0")
				.param("size", "5")
				.contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isOk())
				// Top-level fields
				.andExpect(jsonPath("$.status").value(200))
				.andExpect(jsonPath("$.message").value("勤怠記録の取得に成功しました。"))
				// Data array
				.andExpect(jsonPath("$.data").isArray())
				.andExpect(jsonPath("$.data.length()").value(1))
				// Single record verification
				.andExpect(jsonPath("$.data[0].社員番号").value(1))
				.andExpect(jsonPath("$.data[0].勤務日").value("2025-12-01"))
				.andExpect(jsonPath("$.data[0].出勤時間").value("09:00:00"))
				.andExpect(jsonPath("$.data[0].退勤時間").value("18:00:00"))
				.andExpect(jsonPath("$.data[0].勤務時間").value("9h 00m"))
				.andExpect(jsonPath("$.data[0].状態").value("REJECTED"))
				.andExpect(jsonPath("$.data[0].備考").value("Client Meeting"));
	}

	// 認証済み部署で勤怠情報を検索した場合
	@Test
	void test36() throws Exception {
		mockMvc.perform(get("/attendance")
				.param("department", "Engineering")
				.with(httpBasic("manager", "1234")) // authenticated as MANAGER
				.param("page", "0")
				.param("size", "5")
				.accept(MediaType.APPLICATION_JSON))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value(200))
				.andExpect(jsonPath("$.message").value("勤怠記録の取得に成功しました。"))
				.andExpect(jsonPath("$.data").isArray())
				.andExpect(jsonPath("$.data[0].社員番号").value(1))
				.andExpect(jsonPath("$.data[0].勤務日").value("2025-12-01"))
				.andExpect(jsonPath("$.data[0].状態").value("REJECTED"))
				.andExpect(jsonPath("$.data[1].社員番号").value(2))
				.andExpect(jsonPath("$.data[1].状態").value("REJECTED"))
				.andExpect(jsonPath("$.data[2].社員番号").value(8))
				.andExpect(jsonPath("$.data[2].状態").value("PENDING"));
	}

	// 認証済み勤務日で勤怠情報を検索した場合
	@Test
	void test37() throws Exception {
		mockMvc.perform(get("/attendance")
				.with(httpBasic("manager", "1234")) // authenticated as MANAGER
				.param("workDate", "2024-12")
				.param("page", "0")
				.param("size", "5")
				.accept(MediaType.APPLICATION_JSON))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value(200))
				.andExpect(jsonPath("$.message").value("勤怠記録の取得に成功しました。"))
				.andExpect(jsonPath("$.data").isArray())
				.andExpect(jsonPath("$.data.length()").value(1))
				.andExpect(jsonPath("$.data[0].社員番号").value(6))
				.andExpect(jsonPath("$.data[0].勤務日").value("2024-12-01"))
				.andExpect(jsonPath("$.data[0].出勤時間").value("09:00:00"))
				.andExpect(jsonPath("$.data[0].退勤時間").value("18:00:00"))
				.andExpect(jsonPath("$.data[0].勤務時間").value("9h 00m"))
				.andExpect(jsonPath("$.data[0].状態").value("PENDING"))
				.andExpect(jsonPath("$.data[0].備考").value("Client meetingClient "));
	}

	// 認証済み社員IDと部署で勤怠情報を検索した場合
	@Test
	void test38() throws Exception {
		mockMvc.perform(get("/attendance")
				.with(httpBasic("manager", "1234")) // authenticated as MANAGER
				.param("employeeId", "1")
				.param("department", "Engineering")
				.param("page", "0")
				.param("size", "5")
				.accept(MediaType.APPLICATION_JSON))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value(200))
				.andExpect(jsonPath("$.message").value("勤怠記録の取得に成功しました。"))
				.andExpect(jsonPath("$.data").isArray())
				.andExpect(jsonPath("$.data.length()").value(1))
				.andExpect(jsonPath("$.data[0].社員番号").value(1))
				.andExpect(jsonPath("$.data[0].勤務日").value("2025-12-01"))
				.andExpect(jsonPath("$.data[0].出勤時間").value("09:00:00"))
				.andExpect(jsonPath("$.data[0].退勤時間").value("18:00:00"))
				.andExpect(jsonPath("$.data[0].勤務時間").value("9h 00m"))
				.andExpect(jsonPath("$.data[0].状態").value("REJECTED"))
				.andExpect(jsonPath("$.data[0].備考").value("Client Meeting"));
	}

	// 認証済み社員IDと勤務日で勤怠情報を検索した場合
	@Test
	void test39() throws Exception {
		mockMvc.perform(get("/attendance")
				.with(httpBasic("manager", "1234")) // authenticated as MANAGER
				.param("employeeId", "6")
				.param("workDate", "2024-12")
				.param("page", "0")
				.param("size", "5")
				.accept(MediaType.APPLICATION_JSON))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value(200))
				.andExpect(jsonPath("$.message").value("勤怠記録の取得に成功しました。"))
				.andExpect(jsonPath("$.data").isArray())
				.andExpect(jsonPath("$.data.length()").value(1))
				.andExpect(jsonPath("$.data[0].社員番号").value(6))
				.andExpect(jsonPath("$.data[0].勤務日").value("2024-12-01"))
				.andExpect(jsonPath("$.data[0].出勤時間").value("09:00:00"))
				.andExpect(jsonPath("$.data[0].退勤時間").value("18:00:00"))
				.andExpect(jsonPath("$.data[0].勤務時間").value("9h 00m"))
				.andExpect(jsonPath("$.data[0].状態").value("PENDING"))
				.andExpect(jsonPath("$.data[0].備考").value("Client meetingClient "));
	}

	// 認証済み部署と勤務日で勤怠情報を検索した場合
	@Test
	void test40() throws Exception {
		mockMvc.perform(get("/attendance")
				.with(httpBasic("manager", "1234")) // authenticated as MANAGER
				.param("department", "IT")
				.param("workDate", "2024-12")
				.param("page", "0")
				.param("size", "5")
				.accept(MediaType.APPLICATION_JSON))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value(200))
				.andExpect(jsonPath("$.message").value("勤怠記録の取得に成功しました。"))
				.andExpect(jsonPath("$.data").isArray())
				.andExpect(jsonPath("$.data.length()").value(1))
				.andExpect(jsonPath("$.data[0].社員番号").value(6))
				.andExpect(jsonPath("$.data[0].勤務日").value("2024-12-01"))
				.andExpect(jsonPath("$.data[0].出勤時間").value("09:00:00"))
				.andExpect(jsonPath("$.data[0].退勤時間").value("18:00:00"))
				.andExpect(jsonPath("$.data[0].勤務時間").value("9h 00m"))
				.andExpect(jsonPath("$.data[0].状態").value("PENDING"))
				.andExpect(jsonPath("$.data[0].備考").value("Client meetingClient "));
	}

	// 社員ID・部署・勤務日に該当する勤怠データが存在しない場合
	@Test
	void test41() throws Exception {
		mockMvc.perform(get("/attendance")
				.param("employeeId", "79")
				.param("department", "IT")
				.param("workDate", "2024-12")
				.param("page", "0")
				.param("size", "5")
				.with(httpBasic("manager", "1234")) // authenticated as MANAGER
				.accept(MediaType.APPLICATION_JSON))
				.andExpect(status().isNotFound())
				.andExpect(content().contentType(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.error").value("データが見つかりません"))
				.andExpect(jsonPath("$.message").value("該当する勤怠データが見つかりませんでした。"));
	}

	// 社員IDの形式が不正な場合
	@Test
	void test42() throws Exception {
		mockMvc.perform(get("/attendance")
				.param("employeeId", "YYY") // invalid format
				.param("department", "IT")
				.param("workDate", "2024-12")
				.param("page", "0")
				.param("size", "5")
				.with(httpBasic("manager", "1234")) // authenticated as MANAGER
				.accept(MediaType.APPLICATION_JSON))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentType(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.error").value("不正な入力値です"))
				.andExpect(jsonPath("$.message").value("社員IDは数値で入力してください。"));
	}

	// 勤務日(workDate)の形式が不正な場合
	@Test
	void test43() throws Exception {
		mockMvc.perform(get("/attendance")
				.param("employeeId", "4")
				.param("department", "IT")
				.param("workDate", "2024Y12") // invalid format (should be YYYY-MM or YYYY-MM-DD)
				.param("page", "0")
				.param("size", "5")
				.with(httpBasic("manager", "1234")) // authenticated as MANAGER
				.accept(MediaType.APPLICATION_JSON))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentType(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.error").value("入力値が不正です"))
				.andExpect(jsonPath("$.message").value("日付は 'YYYY-MM' の形式で入力してください"));
	}
}
