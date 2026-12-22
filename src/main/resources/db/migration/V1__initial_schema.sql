-- HarvesterHUb V1 Initial Schema (MySQL 8.x / InnoDB / utf8mb4)
-- Monetary columns use DECIMAL(19,2); fuel quantities DECIMAL(12,3); unit costs DECIMAL(19,4).

CREATE TABLE roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(40) NOT NULL,
    CONSTRAINT uk_roles_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL,
    phone VARCHAR(30) NULL,
    password_hash VARCHAR(100) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    preferred_role VARCHAR(40) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_users_email UNIQUE (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES roles (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE user_profiles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    address VARCHAR(255) NULL,
    village VARCHAR(120) NULL,
    district VARCHAR(120) NULL,
    state VARCHAR(100) NULL,
    license_number VARCHAR(60) NULL,
    license_expiry DATE NULL,
    emergency_contact VARCHAR(80) NULL,
    bio VARCHAR(500) NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_user_profiles_user UNIQUE (user_id),
    CONSTRAINT fk_user_profiles_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE businesses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(160) NOT NULL,
    registration_no VARCHAR(80) NULL,
    owner_id BIGINT NOT NULL,
    village VARCHAR(120) NULL,
    district VARCHAR(120) NULL,
    state VARCHAR(100) NULL,
    contact_phone VARCHAR(30) NULL,
    financial_year_start_month INT NOT NULL DEFAULT 4,
    fuel_accounting_mode VARCHAR(30) NOT NULL DEFAULT 'WEIGHTED_AVERAGE',
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_businesses_owner FOREIGN KEY (owner_id) REFERENCES users (id),
    INDEX idx_businesses_owner (owner_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE partnerships (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    business_id BIGINT NOT NULL,
    name VARCHAR(160) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    agreement_date DATE NULL,
    effective_date DATE NULL,
    settlement_note VARCHAR(500) NULL,
    current_version_no INT NOT NULL DEFAULT 1,
    created_by_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_partnerships_business FOREIGN KEY (business_id) REFERENCES businesses (id),
    CONSTRAINT fk_partnerships_creator FOREIGN KEY (created_by_id) REFERENCES users (id),
    INDEX idx_partnerships_business (business_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE partnership_members (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    partnership_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    member_role VARCHAR(30) NOT NULL,
    profit_share_pct DECIMAL(7,4) NOT NULL DEFAULT 0.0000,
    expense_share_pct DECIMAL(7,4) NOT NULL DEFAULT 0.0000,
    opening_balance DECIMAL(19,2) NOT NULL DEFAULT 0.00,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    joined_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_partnership_member UNIQUE (partnership_id, user_id),
    CONSTRAINT fk_pm_partnership FOREIGN KEY (partnership_id) REFERENCES partnerships (id),
    CONSTRAINT fk_pm_user FOREIGN KEY (user_id) REFERENCES users (id),
    INDEX idx_pm_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE agreement_versions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    partnership_id BIGINT NOT NULL,
    version_no INT NOT NULL,
    summary VARCHAR(500) NOT NULL,
    profit_terms_json TEXT NOT NULL,
    expense_terms_json TEXT NOT NULL,
    settlement_rules VARCHAR(1000) NULL,
    approval_policy VARCHAR(255) NOT NULL,
    effective_date DATE NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_by_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_agreement_version UNIQUE (partnership_id, version_no),
    CONSTRAINT fk_av_partnership FOREIGN KEY (partnership_id) REFERENCES partnerships (id),
    CONSTRAINT fk_av_creator FOREIGN KEY (created_by_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE partnership_invitations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    partnership_id BIGINT NOT NULL,
    business_id BIGINT NOT NULL,
    token_hash VARCHAR(128) NOT NULL,
    intended_email VARCHAR(160) NOT NULL,
    proposed_profit_pct DECIMAL(7,4) NOT NULL,
    proposed_expense_pct DECIMAL(7,4) NOT NULL,
    proposed_terms VARCHAR(1000) NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    expires_at DATETIME(6) NOT NULL,
    responded_at DATETIME(6) NULL,
    invited_by_id BIGINT NOT NULL,
    accepted_by_id BIGINT NULL,
    created_at DATETIME(6) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_pi_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_pi_partnership FOREIGN KEY (partnership_id) REFERENCES partnerships (id),
    CONSTRAINT fk_pi_business FOREIGN KEY (business_id) REFERENCES businesses (id),
    CONSTRAINT fk_pi_inviter FOREIGN KEY (invited_by_id) REFERENCES users (id),
    CONSTRAINT fk_pi_acceptor FOREIGN KEY (accepted_by_id) REFERENCES users (id),
    INDEX idx_pi_email (intended_email),
    INDEX idx_pi_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE partnership_change_requests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    partnership_id BIGINT NOT NULL,
    requested_by_id BIGINT NOT NULL,
    request_type VARCHAR(50) NOT NULL,
    target_entity VARCHAR(80) NOT NULL,
    target_record_id BIGINT NULL,
    original_record_version BIGINT NULL,
    proposed_summary VARCHAR(400) NOT NULL,
    proposed_payload_json TEXT NOT NULL,
    reason VARCHAR(600) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    resolution_note VARCHAR(500) NULL,
    resolved_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_pcr_partnership FOREIGN KEY (partnership_id) REFERENCES partnerships (id),
    CONSTRAINT fk_pcr_requester FOREIGN KEY (requested_by_id) REFERENCES users (id),
    INDEX idx_pcr_status (status),
    INDEX idx_pcr_partnership (partnership_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE approvals (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    change_request_id BIGINT NOT NULL,
    approver_user_id BIGINT NOT NULL,
    decision VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    comment VARCHAR(500) NULL,
    decided_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_approval_req_user UNIQUE (change_request_id, approver_user_id),
    CONSTRAINT fk_app_request FOREIGN KEY (change_request_id) REFERENCES partnership_change_requests (id),
    CONSTRAINT fk_app_user FOREIGN KEY (approver_user_id) REFERENCES users (id),
    INDEX idx_app_user_decision (approver_user_id, decision)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE machines (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    business_id BIGINT NOT NULL,
    machine_name VARCHAR(140) NOT NULL,
    registration_number VARCHAR(80) NOT NULL,
    make VARCHAR(100) NULL,
    model VARCHAR(100) NULL,
    purchase_date DATE NULL,
    purchase_price DECIMAL(19,2) NULL,
    current_status VARCHAR(30) NOT NULL DEFAULT 'AVAILABLE',
    assigned_driver_id BIGINT NULL,
    partnership_id BIGINT NULL,
    notes VARCHAR(600) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_machine_business_reg UNIQUE (business_id, registration_number),
    CONSTRAINT fk_machines_business FOREIGN KEY (business_id) REFERENCES businesses (id),
    CONSTRAINT fk_machines_driver FOREIGN KEY (assigned_driver_id) REFERENCES users (id),
    CONSTRAINT fk_machines_partnership FOREIGN KEY (partnership_id) REFERENCES partnerships (id),
    INDEX idx_machines_business_status (business_id, current_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE machine_assignments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    machine_id BIGINT NOT NULL,
    driver_id BIGINT NOT NULL,
    assigned_from DATE NOT NULL,
    assigned_to DATE NULL,
    notes VARCHAR(400) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_ma_machine FOREIGN KEY (machine_id) REFERENCES machines (id),
    CONSTRAINT fk_ma_driver FOREIGN KEY (driver_id) REFERENCES users (id),
    INDEX idx_ma_driver (driver_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE farmers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    business_id BIGINT NOT NULL,
    name VARCHAR(140) NOT NULL,
    phone VARCHAR(30) NULL,
    village VARCHAR(120) NULL,
    district VARCHAR(120) NULL,
    notes VARCHAR(500) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_farmers_business FOREIGN KEY (business_id) REFERENCES businesses (id),
    INDEX idx_farmers_business (business_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE employees (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    business_id BIGINT NOT NULL,
    user_id BIGINT NULL,
    full_name VARCHAR(140) NOT NULL,
    role_type VARCHAR(30) NOT NULL,
    phone VARCHAR(30) NULL,
    address VARCHAR(255) NULL,
    license_number VARCHAR(60) NULL,
    license_expiry DATE NULL,
    joining_date DATE NULL,
    default_daily_wage DECIMAL(19,2) NOT NULL DEFAULT 0.00,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    notes VARCHAR(500) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_employees_business FOREIGN KEY (business_id) REFERENCES businesses (id),
    CONSTRAINT fk_employees_user FOREIGN KEY (user_id) REFERENCES users (id),
    INDEX idx_employees_business (business_id),
    INDEX idx_employees_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE work_entries (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    business_id BIGINT NOT NULL,
    machine_id BIGINT NOT NULL,
    farmer_id BIGINT NOT NULL,
    work_date DATE NOT NULL,
    village VARCHAR(120) NULL,
    crop_or_work_type VARCHAR(120) NOT NULL,
    land_area DECIMAL(12,2) NOT NULL,
    area_unit VARCHAR(30) NOT NULL DEFAULT 'ACRE',
    agreed_rate DECIMAL(19,2) NOT NULL,
    calculated_charge DECIMAL(19,2) NOT NULL,
    driver_employee_id BIGINT NULL,
    helper_employee_id BIGINT NULL,
    operating_hours DECIMAL(10,2) NULL,
    work_status VARCHAR(30) NOT NULL DEFAULT 'COMPLETED',
    payment_status VARCHAR(30) NOT NULL DEFAULT 'UNPAID',
    notes VARCHAR(600) NULL,
    period_closed BOOLEAN NOT NULL DEFAULT FALSE,
    created_by_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_we_business FOREIGN KEY (business_id) REFERENCES businesses (id),
    CONSTRAINT fk_we_machine FOREIGN KEY (machine_id) REFERENCES machines (id),
    CONSTRAINT fk_we_farmer FOREIGN KEY (farmer_id) REFERENCES farmers (id),
    CONSTRAINT fk_we_driver FOREIGN KEY (driver_employee_id) REFERENCES employees (id),
    CONSTRAINT fk_we_helper FOREIGN KEY (helper_employee_id) REFERENCES employees (id),
    CONSTRAINT fk_we_creator FOREIGN KEY (created_by_id) REFERENCES users (id),
    INDEX idx_we_business_date (business_id, work_date),
    INDEX idx_we_machine (machine_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE customer_charges (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    business_id BIGINT NOT NULL,
    farmer_id BIGINT NOT NULL,
    work_entry_id BIGINT NULL,
    charge_date DATE NOT NULL,
    description VARCHAR(300) NOT NULL,
    amount DECIMAL(19,2) NOT NULL,
    paid_amount DECIMAL(19,2) NOT NULL DEFAULT 0.00,
    due_date DATE NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    created_by_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_cc_work_entry UNIQUE (work_entry_id),
    CONSTRAINT fk_cc_business FOREIGN KEY (business_id) REFERENCES businesses (id),
    CONSTRAINT fk_cc_farmer FOREIGN KEY (farmer_id) REFERENCES farmers (id),
    CONSTRAINT fk_cc_work_entry FOREIGN KEY (work_entry_id) REFERENCES work_entries (id),
    CONSTRAINT fk_cc_creator FOREIGN KEY (created_by_id) REFERENCES users (id),
    INDEX idx_cc_business_date (business_id, charge_date),
    INDEX idx_cc_farmer (farmer_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE customer_payments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    business_id BIGINT NOT NULL,
    farmer_id BIGINT NOT NULL,
    charge_id BIGINT NOT NULL,
    payment_date DATE NOT NULL,
    amount DECIMAL(19,2) NOT NULL,
    payment_method VARCHAR(40) NOT NULL DEFAULT 'CASH',
    reference_no VARCHAR(100) NULL,
    notes VARCHAR(400) NULL,
    recorded_by_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_cp_business FOREIGN KEY (business_id) REFERENCES businesses (id),
    CONSTRAINT fk_cp_farmer FOREIGN KEY (farmer_id) REFERENCES farmers (id),
    CONSTRAINT fk_cp_charge FOREIGN KEY (charge_id) REFERENCES customer_charges (id),
    CONSTRAINT fk_cp_recorder FOREIGN KEY (recorded_by_id) REFERENCES users (id),
    INDEX idx_cp_business_date (business_id, payment_date),
    INDEX idx_cp_charge (charge_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE expense_categories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(40) NOT NULL,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(255) NULL,
    system_default BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT uk_ec_code UNIQUE (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE fuel_purchases (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    business_id BIGINT NOT NULL,
    machine_id BIGINT NULL,
    purchase_date DATE NOT NULL,
    quantity_litres DECIMAL(12,3) NOT NULL,
    price_per_litre DECIMAL(19,4) NOT NULL,
    total_cost DECIMAL(19,2) NOT NULL,
    supplier VARCHAR(160) NULL,
    invoice_ref VARCHAR(100) NULL,
    actual_payer_user_id BIGINT NULL,
    payer_type VARCHAR(30) NOT NULL DEFAULT 'BUSINESS',
    payment_status VARCHAR(30) NOT NULL DEFAULT 'PAID',
    notes VARCHAR(400) NULL,
    created_by_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_fp_business FOREIGN KEY (business_id) REFERENCES businesses (id),
    CONSTRAINT fk_fp_machine FOREIGN KEY (machine_id) REFERENCES machines (id),
    CONSTRAINT fk_fp_payer FOREIGN KEY (actual_payer_user_id) REFERENCES users (id),
    CONSTRAINT fk_fp_creator FOREIGN KEY (created_by_id) REFERENCES users (id),
    INDEX idx_fp_business_date (business_id, purchase_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE fuel_consumptions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    business_id BIGINT NOT NULL,
    machine_id BIGINT NOT NULL,
    work_entry_id BIGINT NULL,
    consumption_date DATE NOT NULL,
    quantity_litres DECIMAL(12,3) NOT NULL,
    unit_cost_applied DECIMAL(19,4) NOT NULL,
    total_cost_recognized DECIMAL(19,2) NOT NULL,
    operating_hours DECIMAL(10,2) NULL,
    notes VARCHAR(400) NULL,
    recorded_by_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_fc_business FOREIGN KEY (business_id) REFERENCES businesses (id),
    CONSTRAINT fk_fc_machine FOREIGN KEY (machine_id) REFERENCES machines (id),
    CONSTRAINT fk_fc_work FOREIGN KEY (work_entry_id) REFERENCES work_entries (id),
    CONSTRAINT fk_fc_recorder FOREIGN KEY (recorded_by_id) REFERENCES users (id),
    INDEX idx_fc_business_date (business_id, consumption_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE fuel_stock_movements (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    business_id BIGINT NOT NULL,
    movement_date DATE NOT NULL,
    movement_type VARCHAR(30) NOT NULL,
    quantity_litres DECIMAL(12,3) NOT NULL,
    unit_cost DECIMAL(19,4) NOT NULL,
    value_delta DECIMAL(19,2) NOT NULL,
    balance_litres DECIMAL(12,3) NOT NULL,
    balance_value DECIMAL(19,2) NOT NULL,
    reference_type VARCHAR(40) NULL,
    reference_id BIGINT NULL,
    notes VARCHAR(400) NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_fsm_business FOREIGN KEY (business_id) REFERENCES businesses (id),
    INDEX idx_fsm_business_date (business_id, movement_date, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE wage_entries (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    business_id BIGINT NOT NULL,
    employee_id BIGINT NOT NULL,
    machine_id BIGINT NULL,
    work_entry_id BIGINT NULL,
    work_date DATE NOT NULL,
    wage_earned DECIMAL(19,2) NOT NULL,
    adjustments DECIMAL(19,2) NOT NULL DEFAULT 0.00,
    amount_paid DECIMAL(19,2) NOT NULL DEFAULT 0.00,
    status VARCHAR(30) NOT NULL DEFAULT 'CONFIRMED',
    notes VARCHAR(400) NULL,
    created_by_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_wge_business FOREIGN KEY (business_id) REFERENCES businesses (id),
    CONSTRAINT fk_wge_employee FOREIGN KEY (employee_id) REFERENCES employees (id),
    CONSTRAINT fk_wge_machine FOREIGN KEY (machine_id) REFERENCES machines (id),
    CONSTRAINT fk_wge_work FOREIGN KEY (work_entry_id) REFERENCES work_entries (id),
    CONSTRAINT fk_wge_creator FOREIGN KEY (created_by_id) REFERENCES users (id),
    INDEX idx_wge_business_date (business_id, work_date),
    INDEX idx_wge_employee (employee_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE wage_payments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    business_id BIGINT NOT NULL,
    employee_id BIGINT NOT NULL,
    wage_entry_id BIGINT NOT NULL,
    payment_date DATE NOT NULL,
    amount DECIMAL(19,2) NOT NULL,
    payment_method VARCHAR(40) NOT NULL DEFAULT 'CASH',
    reference_no VARCHAR(100) NULL,
    notes VARCHAR(400) NULL,
    recorded_by_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_wgp_business FOREIGN KEY (business_id) REFERENCES businesses (id),
    CONSTRAINT fk_wgp_employee FOREIGN KEY (employee_id) REFERENCES employees (id),
    CONSTRAINT fk_wgp_entry FOREIGN KEY (wage_entry_id) REFERENCES wage_entries (id),
    CONSTRAINT fk_wgp_recorder FOREIGN KEY (recorded_by_id) REFERENCES users (id),
    INDEX idx_wgp_business_date (business_id, payment_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE expenses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    business_id BIGINT NOT NULL,
    machine_id BIGINT NULL,
    work_entry_id BIGINT NULL,
    partnership_id BIGINT NULL,
    category_id BIGINT NOT NULL,
    expense_date DATE NOT NULL,
    amount DECIMAL(19,2) NOT NULL,
    description VARCHAR(400) NOT NULL,
    actual_payer_user_id BIGINT NULL,
    payer_type VARCHAR(30) NOT NULL DEFAULT 'BUSINESS',
    allocation_mode VARCHAR(30) NOT NULL DEFAULT 'BUSINESS_ONLY',
    payment_status VARCHAR(30) NOT NULL DEFAULT 'UNPAID',
    paid_amount DECIMAL(19,2) NOT NULL DEFAULT 0.00,
    receipt_ref VARCHAR(120) NULL,
    source_fuel_consumption_id BIGINT NULL,
    source_wage_entry_id BIGINT NULL,
    notes VARCHAR(500) NULL,
    created_by_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_exp_fuel_cons UNIQUE (source_fuel_consumption_id),
    CONSTRAINT uk_exp_wage_entry UNIQUE (source_wage_entry_id),
    CONSTRAINT fk_exp_business FOREIGN KEY (business_id) REFERENCES businesses (id),
    CONSTRAINT fk_exp_machine FOREIGN KEY (machine_id) REFERENCES machines (id),
    CONSTRAINT fk_exp_work FOREIGN KEY (work_entry_id) REFERENCES work_entries (id),
    CONSTRAINT fk_exp_partnership FOREIGN KEY (partnership_id) REFERENCES partnerships (id),
    CONSTRAINT fk_exp_category FOREIGN KEY (category_id) REFERENCES expense_categories (id),
    CONSTRAINT fk_exp_payer FOREIGN KEY (actual_payer_user_id) REFERENCES users (id),
    CONSTRAINT fk_exp_fuel FOREIGN KEY (source_fuel_consumption_id) REFERENCES fuel_consumptions (id),
    CONSTRAINT fk_exp_wage FOREIGN KEY (source_wage_entry_id) REFERENCES wage_entries (id),
    CONSTRAINT fk_exp_creator FOREIGN KEY (created_by_id) REFERENCES users (id),
    INDEX idx_exp_business_date (business_id, expense_date),
    INDEX idx_exp_machine (machine_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE payments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    business_id BIGINT NOT NULL,
    expense_id BIGINT NULL,
    partnership_id BIGINT NULL,
    direction VARCHAR(10) NOT NULL,
    payment_type VARCHAR(40) NOT NULL,
    payment_date DATE NOT NULL,
    amount DECIMAL(19,2) NOT NULL,
    payment_method VARCHAR(40) NOT NULL DEFAULT 'CASH',
    payer_or_payee VARCHAR(160) NULL,
    reference_no VARCHAR(100) NULL,
    notes VARCHAR(400) NULL,
    recorded_by_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_pay_business FOREIGN KEY (business_id) REFERENCES businesses (id),
    CONSTRAINT fk_pay_expense FOREIGN KEY (expense_id) REFERENCES expenses (id),
    CONSTRAINT fk_pay_partnership FOREIGN KEY (partnership_id) REFERENCES partnerships (id),
    CONSTRAINT fk_pay_recorder FOREIGN KEY (recorded_by_id) REFERENCES users (id),
    INDEX idx_pay_business_date (business_id, payment_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE partner_settlement_entries (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    partnership_id BIGINT NOT NULL,
    business_id BIGINT NOT NULL,
    partner_user_id BIGINT NOT NULL,
    entry_date DATE NOT NULL,
    entry_type VARCHAR(40) NOT NULL,
    amount_signed DECIMAL(19,2) NOT NULL,
    source_type VARCHAR(40) NULL,
    source_id BIGINT NULL,
    description VARCHAR(400) NOT NULL,
    agreement_version_no INT NULL,
    created_by_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_pse_partnership FOREIGN KEY (partnership_id) REFERENCES partnerships (id),
    CONSTRAINT fk_pse_business FOREIGN KEY (business_id) REFERENCES businesses (id),
    CONSTRAINT fk_pse_partner FOREIGN KEY (partner_user_id) REFERENCES users (id),
    CONSTRAINT fk_pse_creator FOREIGN KEY (created_by_id) REFERENCES users (id),
    INDEX idx_pse_partnership_partner (partnership_id, partner_user_id, entry_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE period_closings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    business_id BIGINT NOT NULL,
    partnership_id BIGINT NULL,
    period_label VARCHAR(40) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    agreement_version_no INT NULL,
    calculation_rule_version VARCHAR(30) NOT NULL,
    total_income DECIMAL(19,2) NOT NULL,
    total_expenses DECIMAL(19,2) NOT NULL,
    operating_profit DECIMAL(19,2) NOT NULL,
    cash_inflow DECIMAL(19,2) NOT NULL,
    cash_outflow DECIMAL(19,2) NOT NULL,
    net_cash_flow DECIMAL(19,2) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'CLOSED',
    closed_by_id BIGINT NOT NULL,
    closed_at DATETIME(6) NOT NULL,
    notes VARCHAR(500) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_pc_business FOREIGN KEY (business_id) REFERENCES businesses (id),
    CONSTRAINT fk_pc_partnership FOREIGN KEY (partnership_id) REFERENCES partnerships (id),
    CONSTRAINT fk_pc_closer FOREIGN KEY (closed_by_id) REFERENCES users (id),
    INDEX idx_pc_business_dates (business_id, start_date, end_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE closing_snapshot_lines (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    period_closing_id BIGINT NOT NULL,
    line_type VARCHAR(40) NOT NULL,
    reference_label VARCHAR(200) NOT NULL,
    partner_user_id BIGINT NULL,
    amount DECIMAL(19,2) NOT NULL,
    details VARCHAR(500) NULL,
    CONSTRAINT fk_csl_closing FOREIGN KEY (period_closing_id) REFERENCES period_closings (id),
    CONSTRAINT fk_csl_partner FOREIGN KEY (partner_user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE job_listings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    business_id BIGINT NOT NULL,
    title VARCHAR(160) NOT NULL,
    location VARCHAR(160) NOT NULL,
    experience_req VARCHAR(160) NULL,
    license_req VARCHAR(160) NULL,
    wage_range VARCHAR(120) NULL,
    employment_type VARCHAR(40) NOT NULL DEFAULT 'SEASONAL',
    description TEXT NOT NULL,
    deadline DATE NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    created_by_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_jl_business FOREIGN KEY (business_id) REFERENCES businesses (id),
    CONSTRAINT fk_jl_creator FOREIGN KEY (created_by_id) REFERENCES users (id),
    INDEX idx_jl_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE job_applications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    job_listing_id BIGINT NOT NULL,
    applicant_user_id BIGINT NOT NULL,
    full_name VARCHAR(140) NOT NULL,
    phone VARCHAR(30) NOT NULL,
    experience_years INT NULL,
    license_number VARCHAR(60) NULL,
    cover_note VARCHAR(1000) NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED',
    recruiter_notes VARCHAR(600) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_ja_job_applicant UNIQUE (job_listing_id, applicant_user_id),
    CONSTRAINT fk_ja_job FOREIGN KEY (job_listing_id) REFERENCES job_listings (id),
    CONSTRAINT fk_ja_applicant FOREIGN KEY (applicant_user_id) REFERENCES users (id),
    INDEX idx_ja_applicant (applicant_user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE audit_events (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    business_id BIGINT NULL,
    actor_user_id BIGINT NULL,
    actor_email VARCHAR(160) NULL,
    action VARCHAR(80) NOT NULL,
    entity_type VARCHAR(80) NOT NULL,
    entity_id VARCHAR(60) NULL,
    reason VARCHAR(500) NULL,
    previous_values TEXT NULL,
    new_values TEXT NULL,
    related_request_id BIGINT NULL,
    created_at DATETIME(6) NOT NULL,
    INDEX idx_audit_business_time (business_id, created_at),
    INDEX idx_audit_entity (entity_type, entity_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    recipient_user_id BIGINT NOT NULL,
    business_id BIGINT NULL,
    category VARCHAR(40) NOT NULL,
    title VARCHAR(160) NOT NULL,
    message VARCHAR(600) NOT NULL,
    link_url VARCHAR(255) NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_notif_recipient FOREIGN KEY (recipient_user_id) REFERENCES users (id),
    INDEX idx_notif_recipient_read (recipient_user_id, is_read, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
