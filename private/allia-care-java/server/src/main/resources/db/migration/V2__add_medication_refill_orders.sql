CREATE TABLE medication_refill_orders (
    id UUID PRIMARY KEY,
    treatment_plan_id UUID NOT NULL REFERENCES treatment_plans(id) ON DELETE CASCADE,
    requested_date DATE NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_refill_orders_treatment_plan_id ON medication_refill_orders(treatment_plan_id);
CREATE INDEX idx_refill_orders_status ON medication_refill_orders(status);
CREATE INDEX idx_refill_orders_requested_date ON medication_refill_orders(requested_date);
