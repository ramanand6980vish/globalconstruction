package com.globalconstruction.portal.payroll.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "advance_recovery_schedule")
public class AdvanceRecoverySchedule {

    @Id
    @Column(name = "recovery_id", length = 40)
    private String recoveryId;

    @Column(name = "advance_id", nullable = false, length = 36)
    private String advanceId;

    @Column(name = "company_id", nullable = false, length = 30)
    private String companyId;

    @Column(name = "employee_id", nullable = false, length = 36)
    private String employeeId;

    @Column(name = "payroll_month", nullable = false)
    private Integer payrollMonth;

    @Column(name = "payroll_year", nullable = false)
    private Integer payrollYear;

    @Column(name = "recovery_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal recoveryAmount;

    @Column(name = "status", nullable = false, length = 20)
    private String status = "SCHEDULED";

    @Column(name = "payroll_detail_id", length = 255)
    private String payrollDetailId;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public AdvanceRecoverySchedule() {
    }

    @PrePersist
    public void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    public void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public String getRecoveryId() { return recoveryId; }
    public void setRecoveryId(String recoveryId) { this.recoveryId = recoveryId; }

    public String getAdvanceId() { return advanceId; }
    public void setAdvanceId(String advanceId) { this.advanceId = advanceId; }

    public String getCompanyId() { return companyId; }
    public void setCompanyId(String companyId) { this.companyId = companyId; }

    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }

    public Integer getPayrollMonth() { return payrollMonth; }
    public void setPayrollMonth(Integer payrollMonth) { this.payrollMonth = payrollMonth; }

    public Integer getPayrollYear() { return payrollYear; }
    public void setPayrollYear(Integer payrollYear) { this.payrollYear = payrollYear; }

    public BigDecimal getRecoveryAmount() { return recoveryAmount; }
    public void setRecoveryAmount(BigDecimal recoveryAmount) {
        this.recoveryAmount = recoveryAmount;
    }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getPayrollDetailId() { return payrollDetailId; }
    public void setPayrollDetailId(String payrollDetailId) {
        this.payrollDetailId = payrollDetailId;
    }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}