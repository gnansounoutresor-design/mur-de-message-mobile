-- Stockage des photos du mur mobile.
insert into storage.buckets (id, name, public)
values ('mobile-photos', 'mobile-photos', true)
on conflict (id) do update set public = true;

create policy "mobile users can upload photos"
on storage.objects for insert
to anon, authenticated
with check (bucket_id = 'mobile-photos' and name like 'walls/%');

create policy "mobile users can read photos"
on storage.objects for select
to anon, authenticated
using (bucket_id = 'mobile-photos');
