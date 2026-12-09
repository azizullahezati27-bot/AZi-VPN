-- AZi VPN shared account and subscription data model.
-- Target: Supabase PostgreSQL. Review and apply only to a dedicated AZi VPN project.
-- This file intentionally contains no real credentials, prices, or server private keys.

create table if not exists public.vpn_plans (
  id text primary key,
  name text not null,
  description text not null,
  billing_period text not null default 'month' check (billing_period = 'month'),
  data_limit_bytes bigint,
  price_minor integer,
  currency text not null default 'USD',
  is_active boolean not null default true,
  sort_order integer not null default 0,
  created_at timestamptz not null default now(),
  constraint vpn_plan_data_limit_valid check (data_limit_bytes is null or data_limit_bytes > 0),
  constraint vpn_plan_price_valid check (price_minor is null or price_minor >= 0)
);

insert into public.vpn_plans (id, name, description, data_limit_bytes, price_minor, sort_order)
values
  ('azi-data-monthly', 'AZi Data Plan', 'Monthly plan with a defined data allowance. Allowance and price are pending capacity and cost validation.', 50000000000, null, 1),
  ('azi-unlimited-monthly', 'AZi Unlimited Plan', 'Monthly plan without a fixed data quota, subject to published fair-use and network capacity terms.', null, null, 2),
  ('azi-dedicated-monthly', 'AZi Dedicated Plan', 'Monthly priority or dedicated gateway option where capacity is available.', null, null, 3)
on conflict (id) do update set
  name = excluded.name,
  description = excluded.description,
  data_limit_bytes = excluded.data_limit_bytes,
  sort_order = excluded.sort_order;

create table if not exists public.vpn_gateways (
  id uuid primary key default gen_random_uuid(),
  code text not null unique,
  display_name text not null,
  region text not null,
  endpoint_host text not null,
  endpoint_port integer not null default 51820 check (endpoint_port between 1 and 65535),
  protocol text not null default 'wireguard' check (protocol = 'wireguard'),
  is_active boolean not null default false,
  capacity_state text not null default 'offline' check (capacity_state in ('offline','available','limited','maintenance')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.vpn_subscriptions (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  plan_id text not null references public.vpn_plans(id),
  status text not null check (status in ('pending','active','past_due','cancelled','expired','suspended')),
  provider text,
  provider_subscription_id text,
  current_period_start timestamptz,
  current_period_end timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (provider, provider_subscription_id)
);

create index if not exists vpn_subscriptions_user_status_idx
  on public.vpn_subscriptions(user_id, status, current_period_end desc);

create table if not exists public.vpn_devices (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  platform text not null check (platform in ('android','ios')),
  device_name text not null check (char_length(device_name) between 1 and 80),
  wireguard_public_key text not null,
  status text not null default 'pending' check (status in ('pending','active','revoked')),
  last_seen_at timestamptz,
  created_at timestamptz not null default now(),
  revoked_at timestamptz,
  unique (wireguard_public_key)
);

create index if not exists vpn_devices_user_idx on public.vpn_devices(user_id, created_at desc);

create table if not exists public.vpn_usage_sessions (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  device_id uuid references public.vpn_devices(id) on delete set null,
  gateway_id uuid references public.vpn_gateways(id) on delete set null,
  started_at timestamptz not null,
  ended_at timestamptz,
  bytes_in bigint not null default 0 check (bytes_in >= 0),
  bytes_out bigint not null default 0 check (bytes_out >= 0),
  created_at timestamptz not null default now(),
  constraint vpn_usage_time_valid check (ended_at is null or ended_at >= started_at)
);

create index if not exists vpn_usage_user_started_idx
  on public.vpn_usage_sessions(user_id, started_at desc);

alter table public.vpn_plans enable row level security;
alter table public.vpn_gateways enable row level security;
alter table public.vpn_subscriptions enable row level security;
alter table public.vpn_devices enable row level security;
alter table public.vpn_usage_sessions enable row level security;

-- Explicit table grants are required on projects where Data API exposure is opt-in.
grant select on public.vpn_plans to anon, authenticated;
grant select on public.vpn_gateways to authenticated;
grant select on public.vpn_subscriptions to authenticated;
grant select, insert, delete on public.vpn_devices to authenticated;
grant select on public.vpn_usage_sessions to authenticated;

drop policy if exists "active plans are readable" on public.vpn_plans;
create policy "active plans are readable" on public.vpn_plans
  for select to anon, authenticated using (is_active = true);

drop policy if exists "active gateways are readable" on public.vpn_gateways;
create policy "active gateways are readable" on public.vpn_gateways
  for select to authenticated using (is_active = true and capacity_state in ('available','limited'));

drop policy if exists "users read own subscriptions" on public.vpn_subscriptions;
create policy "users read own subscriptions" on public.vpn_subscriptions
  for select to authenticated using ((select auth.uid()) = user_id);

drop policy if exists "users read own devices" on public.vpn_devices;
create policy "users read own devices" on public.vpn_devices
  for select to authenticated using ((select auth.uid()) = user_id);

drop policy if exists "users register own pending devices" on public.vpn_devices;
create policy "users register own pending devices" on public.vpn_devices
  for insert to authenticated
  with check (
    (select auth.uid()) = user_id
    and status = 'pending'
    and revoked_at is null
  );

drop policy if exists "users delete own devices" on public.vpn_devices;
create policy "users delete own devices" on public.vpn_devices
  for delete to authenticated using ((select auth.uid()) = user_id);

drop policy if exists "users read own usage" on public.vpn_usage_sessions;
create policy "users read own usage" on public.vpn_usage_sessions
  for select to authenticated using ((select auth.uid()) = user_id);

-- Client roles cannot activate subscriptions, enable gateways, update usage,
-- or promote pending devices. Those operations belong to trusted server code.
revoke insert, update, delete on public.vpn_plans from anon, authenticated;
revoke insert, update, delete on public.vpn_gateways from anon, authenticated;
revoke insert, update, delete on public.vpn_subscriptions from anon, authenticated;
revoke update on public.vpn_devices from anon, authenticated;
revoke insert, update, delete on public.vpn_usage_sessions from anon, authenticated;
