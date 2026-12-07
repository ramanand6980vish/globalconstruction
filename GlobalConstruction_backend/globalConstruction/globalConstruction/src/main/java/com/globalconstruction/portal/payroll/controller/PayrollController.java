
package com.globalconstruction.portal.payroll.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.globalconstruction.portal.payroll.dto.AdvanceRecoveryRequest;
import com.globalconstruction.portal.payroll.dto.HolidayRequest;
import com.globalconstruction.portal.payroll.dto.PayrollRunRequest;
import com.globalconstruction.portal.payroll.dto.SalaryRequest;
import com.globalconstruction.portal.payroll.service.PayrollService;

@RestController
@CrossOrigin(origins= {
		"http://localhost:8081",
		"http://localhost:5173",
		"https://globalconstruction.onrender.com"
})
@RequestMapping("/api/payroll")
public class PayrollController {

	private final PayrollService payrollService;

	public PayrollController(PayrollService payrollService) {
		this.payrollService = payrollService;
	}

	// SALARY MASTER

	@PostMapping("/salaries")
	@ResponseStatus(HttpStatus.CREATED)
	public Map<String, Object> createSalary(@RequestBody SalaryRequest request) {
		return payrollService.createSalary(request);
	}

	@GetMapping("/salaries/{employeeId}")
	public List<Map<String, Object>> getEmployeeSalaries(@PathVariable String employeeId) {
		return payrollService.getEmployeeSalaries(employeeId);
	}

	// HOLIDAYS

	@PostMapping("/holidays")
	@ResponseStatus(HttpStatus.CREATED)
	public Map<String, Object> createHoliday(@RequestBody HolidayRequest request) {
		return payrollService.createHoliday(request);
	}

	@GetMapping("/holidays")
	public List<Map<String, Object>> getHolidays(@RequestParam String companyId, @RequestParam int year) {
		return payrollService.getHolidays(companyId, year);
	}

	// LEAVE DECISION

	@PutMapping("/attendance/{attendanceId}/leave-decision")
	public Map<String, Object> updateLeaveDecision(@PathVariable String attendanceId, @RequestParam Boolean paid) {
		return payrollService.updateLeaveDecision(attendanceId, paid);
	}

	// ADVANCE RECOVERY

	@PostMapping("/advance-recovery")
	@ResponseStatus(HttpStatus.CREATED)
	public Map<String, Object> scheduleAdvanceRecovery(@RequestBody AdvanceRecoveryRequest request) {
		return payrollService.scheduleAdvanceRecovery(request);
	}

	// PAYROLL BATCH

	@PostMapping("/runs")
	@ResponseStatus(HttpStatus.ACCEPTED)
	public Map<String, Object> startPayroll(@RequestBody PayrollRunRequest request) throws Exception {
		return payrollService.startPayroll(request);
	}

	@GetMapping("/runs/{runId}")
	public Map<String, Object> getPayrollRun(@PathVariable String runId) {
		return payrollService.getPayrollRun(runId);
	}

	@GetMapping("/runs/{runId}/details")
	public List<Map<String, Object>> getPayrollDetails(@PathVariable String runId) {
		return payrollService.getPayrollDetails(runId);
	}

	@PostMapping("/runs/{runId}/approve")
	public Map<String, Object> approvePayroll(@PathVariable String runId) {
		return payrollService.approvePayroll(runId);
	}

	@PostMapping("/runs/{runId}/finalize")
	public Map<String, Object> finalizePayroll(@PathVariable String runId) {
		return payrollService.finalizePayroll(runId);
	}

	@PostMapping("/payments")
	@ResponseStatus(HttpStatus.CREATED)
	public Map<String, Object> recordPayment(
			@RequestBody com.globalconstruction.portal.payroll.dto.PayrollPaymentRequest request) {

		return payrollService.recordPayment(request);
	}

}
