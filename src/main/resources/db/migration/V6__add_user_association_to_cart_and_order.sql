-- =====================================================
-- CART USER ASSOCIATION
-- =====================================================

ALTER TABLE public.carts
    ADD COLUMN user_id UUID;


ALTER TABLE public.carts
    ADD CONSTRAINT fk_carts_user
        FOREIGN KEY (user_id)
        REFERENCES public.users(id)
        ON DELETE RESTRICT;


CREATE INDEX idx_carts_user_id
    ON public.carts(user_id);


-- =====================================================
-- ORDER USER ASSOCIATION
-- =====================================================

ALTER TABLE public.orders
    ADD COLUMN user_id UUID;


ALTER TABLE public.orders
    ADD CONSTRAINT fk_orders_user
        FOREIGN KEY (user_id)
        REFERENCES public.users(id)
        ON DELETE RESTRICT;


CREATE INDEX idx_orders_user_id
    ON public.orders(user_id);