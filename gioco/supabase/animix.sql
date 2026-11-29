-- Animix: il database della parte online (Supabase / Postgres).
-- Si applica una volta su un progetto nuovo: SQL Editor -> incolla tutto -> Run.
--
-- Regole di sicurezza (vedi Tecnica/Stack Kotlin e grafica 2.5D nel vault):
-- * tutte le tabelle hanno la Row Level Security attiva e nessuna policy: l'app non può leggerle né scriverle;
-- * l'app chiama solo le funzioni qui sotto, che controllano prima nome e password, poi le regole;
-- * le password sono salvate così come sono (decisione presa: la sicurezza alta non serve), ma solo il server le legge.

-- ------------------------------------------------------------------ tabelle

create table public.giocatori (
  nome text primary key,
  password text,
  partita text,                 -- il salvataggio del gioco (Partita.salva)
  salvata timestamptz,
  zona text,
  x int,
  z int,
  visto timestamptz,            -- ultima volta online
  miele_fino timestamptz,       -- miele: i difensori si stancano la metà
  tipo_riposo text,             -- abilità del livello 30: i difensori di questo tipo si stancano il 5% meno
  difese int not null default 0,          -- missione Muro: attacchi respinti da riferire
  restituire text not null default ''     -- difensori tornati dalle palestre perse, da riconsegnare
);

insert into public.giocatori (nome) values ('Silvy'), ('Roma'), ('Blaze'), ('Maren'), ('Shay'), ('Xenom'), ('Endy');

create table public.palestre (
  id text primary key,
  nome text not null,
  custode text,                 -- chi la tiene all'inizio, se non è di casa
  boss boolean not null default false,
  proprietario text not null default '',  -- '' = ancora del custode o del boss
  accumulati int not null default 0,
  incasso_da timestamptz not null default now(),
  ritirati_oggi int not null default 0,
  giorno_ritiro date
);

insert into public.palestre (id, nome, custode, boss, proprietario) values
  ('casa_Silvy', 'Palestra di casa di Silvy', null, false, 'Silvy'),
  ('casa_Roma', 'Palestra di casa di Roma', null, false, 'Roma'),
  ('casa_Blaze', 'Palestra di casa di Blaze', null, false, 'Blaze'),
  ('casa_Maren', 'Palestra di casa di Maren', null, false, 'Maren'),
  ('casa_Shay', 'Palestra di casa di Shay', null, false, 'Shay'),
  ('casa_Xenom', 'Palestra di casa di Xenom', null, false, 'Xenom'),
  ('casa_Endy', 'Palestra di casa di Endy', null, false, 'Endy'),
  ('malignani', 'Scuola Malignani', 'Volt', false, ''),
  ('zanon', 'Scuola Zanon', 'Gigi', false, ''),
  ('copernico', 'Scuola Copernico', 'Stella', false, ''),
  ('stadio', 'Stadio Friuli', 'Ettore', false, ''),
  ('piscina', 'Piscina di Pasian di Prato', 'Erika', false, ''),
  ('parco_gorizia', 'Parco di Gorizia', 'Mirko', false, ''),
  ('castello', 'Castello di Udine', 'il Custode dell''Angelo', true, ''),
  ('cittafiera', 'Città Fiera', 'il Collezionista', true, ''),
  ('gorizia_centro', 'Centro di Gorizia', 'Vesna', true, '');

create table public.difensori (
  id bigserial primary key,
  palestra text not null references public.palestre(id),
  proprietario text not null references public.giocatori(nome),
  animale text not null,        -- "id|specie|livello|xp|pv|pettorina"
  tipo text not null,           -- ACQUA, ERBA, ...
  energia double precision not null default 1,
  aggiornato timestamptz not null default now()
);

create table public.notizie (
  id bigserial primary key,
  quando timestamptz not null default now(),
  testo text not null
);

create table public.scambi (
  id bigserial primary key,
  da text not null references public.giocatori(nome),
  a text not null references public.giocatori(nome),
  offerta text not null default '',    -- animali di chi propone, uno per riga
  coin_da int not null default 0,
  risposta text not null default '',   -- animali di chi risponde
  coin_a int not null default 0,
  stato text not null default 'proposto',  -- proposto, risposto, fatto, annullato
  consegnato_da boolean not null default false,
  consegnato_a boolean not null default false,
  creato timestamptz not null default now()
);

create table public.sfide (
  id bigserial primary key,
  da text not null references public.giocatori(nome),
  a text not null references public.giocatori(nome),
  squadra_da text not null,
  squadra_a text not null default '',
  stato text not null default 'proposta',  -- proposta, accettata, rifiutata, finita
  seme bigint not null default 0,
  mosse text not null default '',          -- righe "turno|nome|azione|qte"
  vincitore text,
  creato timestamptz not null default now(),
  aggiornato timestamptz not null default now()
);

alter table public.giocatori enable row level security;
alter table public.palestre enable row level security;
alter table public.difensori enable row level security;
alter table public.notizie enable row level security;
alter table public.scambi enable row level security;
alter table public.sfide enable row level security;

create index on public.difensori (palestra);
create index on public.scambi (da, a);
create index on public.sfide (da, a);

-- ------------------------------------------------------------------ aiuti interni

create function public._controlla(p_nome text, p_password text) returns void
language plpgsql security definer set search_path = public as $$
begin
  if not exists (select 1 from giocatori where nome = p_nome and password = p_password) then
    raise exception 'Nome o password sbagliati';
  end if;
end $$;

create function public._oggi() returns date
language sql stable set search_path = public as $$ select (now() at time zone 'Europe/Rome')::date $$;

create function public._ms(t timestamptz) returns bigint
language sql immutable set search_path = public as $$ select (extract(epoch from t) * 1000)::bigint $$;

-- Energia di un difensore adesso: -2,5% all'ora, la metà col miele, il 5% in meno con l'abilità del 30.
create function public._energia(d public.difensori) returns double precision
language sql stable set search_path = public as $$
  select greatest(0.0, least(1.0, d.energia - 0.025
    * (case when g.tipo_riposo = d.tipo then 0.95 else 1.0 end)
    * (extract(epoch from (now() - d.aggiornato)) / 3600.0
       - 0.5 * greatest(0.0, extract(epoch from (least(now(), coalesce(g.miele_fino, d.aggiornato)) - d.aggiornato)) / 3600.0))))
  from giocatori g where g.nome = d.proprietario
$$;

-- Coin pronti: 1 ogni 15 minuti per difensore, al massimo 50 al giorno per palestra.
create function public._pendente(p public.palestre) returns int
language sql stable set search_path = public as $$
  select greatest(0, least(
    50 - (case when p.giorno_ritiro = _oggi() then p.ritirati_oggi else 0 end),
    p.accumulati + floor(extract(epoch from (now() - p.incasso_da)) / 900)::int
      * (select count(*) from difensori d where d.palestra = p.id)::int))
$$;

-- Ferma il conto dello stipendio prima di cambiare i difensori.
create function public._fissa(p_id text) returns void
language plpgsql security definer set search_path = public as $$
declare p palestre;
begin
  select * into p from palestre where id = p_id for update;
  update palestre set accumulati = _pendente(p), incasso_da = now() where id = p_id;
end $$;

create function public._notizia(t text) returns void
language sql security definer set search_path = public as $$
  insert into notizie (testo) values (t);
  delete from notizie where id < (select max(id) - 200 from notizie);
$$;

create function public._online(p_nome text, p_zona text) returns boolean
language sql stable security definer set search_path = public as $$
  select exists (select 1 from giocatori where nome = p_nome and zona = p_zona and visto > now() - interval '45 seconds')
$$;

-- ------------------------------------------------------------------ accesso e salvataggio

-- La prima volta la password scelta diventa quella del giocatore; dopo si controlla.
create function public.accedi(p_nome text, p_password text) returns json
language plpgsql security definer set search_path = public as $$
declare g giocatori; nuovo boolean := false;
begin
  if p_password is null or length(p_password) < 4 then
    raise exception 'La password deve avere almeno 4 caratteri';
  end if;
  select * into g from giocatori where nome = p_nome for update;
  if not found then raise exception 'Giocatore sconosciuto'; end if;
  if g.password is null then
    update giocatori set password = p_password where nome = p_nome;
    nuovo := true;
  elsif g.password <> p_password then
    raise exception 'Password sbagliata';
  end if;
  return json_build_object('nuovo', nuovo, 'partita', g.partita, 'salvata', coalesce(_ms(g.salvata), 0));
end $$;

create function public.salva_partita(p_nome text, p_password text, p_partita text, p_salvata bigint,
                                     p_tipo_riposo text, p_miele_fino bigint) returns void
language plpgsql security definer set search_path = public as $$
begin
  perform _controlla(p_nome, p_password);
  if length(p_partita) > 300000 then raise exception 'Salvataggio troppo grande'; end if;
  update giocatori set partita = p_partita, salvata = to_timestamp(p_salvata / 1000.0),
    tipo_riposo = nullif(p_tipo_riposo, ''),
    miele_fino = case when p_miele_fino > 0 then to_timestamp(p_miele_fino / 1000.0) else null end
  where nome = p_nome;
end $$;

-- ------------------------------------------------------------------ stato del mondo (chiamata ogni pochi secondi)

create function public.stato(p_nome text, p_password text, p_zona text, p_x int, p_z int) returns json
language plpgsql security definer set search_path = public as $$
declare
  g giocatori;
  s scambi;
  consegne text := '';
  coin int := 0;
begin
  perform _controlla(p_nome, p_password);
  update giocatori set zona = p_zona, x = p_x, z = p_z, visto = now() where nome = p_nome;
  select * into g from giocatori where nome = p_nome for update;
  update giocatori set restituire = '', difese = 0 where nome = p_nome;
  -- quello che arriva dagli scambi chiusi
  for s in select * from scambi where stato in ('fatto', 'annullato')
      and ((da = p_nome and not consegnato_da) or (a = p_nome and not consegnato_a)) for update loop
    if s.da = p_nome then
      if s.stato = 'fatto' then consegne := consegne || s.risposta; coin := coin + s.coin_a;
      else consegne := consegne || s.offerta; coin := coin + s.coin_da; end if;
      update scambi set consegnato_da = true where id = s.id;
    end if;
    if s.a = p_nome then
      if s.stato = 'fatto' then consegne := consegne || s.offerta; coin := coin + s.coin_da;
      else consegne := consegne || s.risposta; coin := coin + s.coin_a; end if;
      update scambi set consegnato_a = true where id = s.id;
    end if;
  end loop;
  return json_build_object(
    'amici', coalesce((select json_agg(json_build_object('nome', nome, 'x', x, 'z', z)) from giocatori
                       where nome <> p_nome and zona = p_zona and visto > now() - interval '45 seconds'), '[]'),
    'online', coalesce((select json_agg(nome) from giocatori where nome <> p_nome and visto > now() - interval '45 seconds'), '[]'),
    'palestre', (select json_agg(json_build_object('id', p.id, 'proprietario', p.proprietario,
                   'difensori', (select count(*) from difensori d where d.palestra = p.id))) from palestre p),
    'notizie', coalesce((select json_agg(json_build_object('id', n.id, 'quando', _ms(n.quando), 'testo', n.testo) order by n.id desc)
                         from (select * from notizie order by id desc limit 15) n), '[]'),
    'restituire', g.restituire,
    'difese', g.difese,
    'consegne', consegne,
    'coin', coin,
    'scambi', coalesce((select json_agg(json_build_object('id', id, 'da', da, 'a', a, 'offerta', offerta, 'coin_da', coin_da,
                          'risposta', risposta, 'coin_a', coin_a, 'stato', stato))
                        from scambi where (da = p_nome or a = p_nome) and stato in ('proposto', 'risposto')), '[]'),
    'sfide', coalesce((select json_agg(json_build_object('id', id, 'da', da, 'a', a, 'stato', stato))
                       from sfide where (da = p_nome or a = p_nome) and stato in ('proposta', 'accettata')
                       and aggiornato > now() - interval '10 minutes'), '[]')
  );
end $$;

-- ------------------------------------------------------------------ palestre

create function public.palestra(p_nome text, p_password text, p_id text) returns json
language plpgsql security definer set search_path = public as $$
declare p palestre;
begin
  perform _controlla(p_nome, p_password);
  select * into p from palestre where id = p_id;
  if not found then raise exception 'Palestra sconosciuta'; end if;
  return json_build_object(
    'id', p.id, 'proprietario', p.proprietario,
    'pronti', case when p.proprietario = p_nome then _pendente(p) else 0 end,
    'ritirati_oggi', case when p.giorno_ritiro = _oggi() then p.ritirati_oggi else 0 end,
    'difensori', coalesce((select json_agg(json_build_object('id', d.id, 'animale', d.animale, 'tipo', d.tipo,
                            'energia', _energia(d)) order by d.id) from difensori d where d.palestra = p_id), '[]'));
end $$;

create function public.ritira(p_nome text, p_password text, p_id text) returns int
language plpgsql security definer set search_path = public as $$
declare p palestre; n int;
begin
  perform _controlla(p_nome, p_password);
  select * into p from palestre where id = p_id for update;
  if p.proprietario <> p_nome then raise exception 'La palestra non è tua'; end if;
  n := _pendente(p);
  update palestre set accumulati = 0, incasso_da = now(),
    ritirati_oggi = (case when giorno_ritiro = _oggi() then ritirati_oggi else 0 end) + n,
    giorno_ritiro = _oggi()
  where id = p_id;
  return n;
end $$;

create function public.metti_difensore(p_nome text, p_password text, p_id text, p_animale text, p_tipo text) returns bigint
language plpgsql security definer set search_path = public as $$
declare p palestre; nuovo bigint;
begin
  perform _controlla(p_nome, p_password);
  select * into p from palestre where id = p_id for update;
  if p.proprietario <> p_nome then raise exception 'La palestra non è tua'; end if;
  if (select count(*) from difensori where palestra = p_id) >= 3 then raise exception 'Ci sono già 3 difensori'; end if;
  perform _fissa(p_id);
  insert into difensori (palestra, proprietario, animale, tipo) values (p_id, p_nome, p_animale, p_tipo) returning id into nuovo;
  return nuovo;
end $$;

create function public.togli_difensore(p_nome text, p_password text, p_difensore bigint) returns text
language plpgsql security definer set search_path = public as $$
declare d difensori;
begin
  perform _controlla(p_nome, p_password);
  select * into d from difensori where id = p_difensore for update;
  if not found or d.proprietario <> p_nome then raise exception 'Questo difensore non è tuo'; end if;
  perform _fissa(d.palestra);
  delete from difensori where id = p_difensore;
  return d.animale;
end $$;

create function public.nutri(p_nome text, p_password text, p_difensore bigint, p_cibo text) returns double precision
language plpgsql security definer set search_path = public as $$
declare d difensori; e double precision;
begin
  perform _controlla(p_nome, p_password);
  select * into d from difensori where id = p_difensore for update;
  if not found or d.proprietario <> p_nome then raise exception 'Questo difensore non è tuo'; end if;
  e := least(1.0, _energia(d) + case when p_cibo = 'snack' or p_cibo = 'cibo_' || d.tipo then 1.0 else 0.5 end);
  update difensori set energia = e, aggiornato = now() where id = p_difensore;
  return e;
end $$;

-- Esito di un attacco a una palestra. Se vince chi attacca, la palestra passa a lui: i difensori tornano
-- al vecchio proprietario e i coin non ritirati si perdono. Se perde, il proprietario conta una difesa (missione Muro).
-- La lotta la calcola il telefono: tra 7 amici ci si fida.
create function public.conquista(p_nome text, p_password text, p_id text, p_vinto boolean) returns json
language plpgsql security definer set search_path = public as $$
declare p palestre; vecchio text;
begin
  perform _controlla(p_nome, p_password);
  select * into p from palestre where id = p_id for update;
  if not found then raise exception 'Palestra sconosciuta'; end if;
  vecchio := p.proprietario;
  if vecchio = p_nome then raise exception 'La palestra è già tua'; end if;
  if not p_vinto then
    if vecchio <> '' then update giocatori set difese = difese + 1 where nome = vecchio; end if;
    return json_build_object('ok', true, 'proprietario', vecchio);
  end if;
  if vecchio <> '' then
    update giocatori g set restituire = g.restituire || coalesce((select string_agg(d.animale, E'\n') || E'\n'
        from difensori d where d.palestra = p_id and d.proprietario = g.nome), '')
      where g.nome in (select proprietario from difensori where palestra = p_id);
    delete from difensori where palestra = p_id;
    perform _notizia(p_nome || ' ha rubato ' || p.nome || ' a ' || vecchio || '!');
  elsif p.boss then
    perform _notizia(p_nome || ' ha battuto ' || p.custode || ' e ha preso ' || p.nome || '!');
  else
    perform _notizia(p_nome || ' ha conquistato ' || p.nome || ', battendo ' || coalesce(p.custode, 'il custode') || '.');
  end if;
  update palestre set proprietario = p_nome, accumulati = 0, incasso_da = now() where id = p_id;
  return json_build_object('ok', true, 'proprietario', p_nome, 'prima', vecchio);
end $$;

-- ------------------------------------------------------------------ scambi (solo online nello stesso posto)
-- Chi propone e chi risponde lasciano subito sul server quello che danno; alla fine ognuno riceve
-- la parte dell'altro (scambio fatto) o si riprende la sua (scambio annullato). Tutto o niente.

create function public.proponi_scambio(p_nome text, p_password text, p_a text, p_offerta text, p_coin int) returns bigint
language plpgsql security definer set search_path = public as $$
declare io giocatori; nuovo bigint;
begin
  perform _controlla(p_nome, p_password);
  select * into io from giocatori where nome = p_nome;
  if p_coin < 0 then raise exception 'Coin non validi'; end if;
  if not _online(p_a, io.zona) then raise exception '% non è online qui', p_a; end if;
  if exists (select 1 from scambi where stato in ('proposto', 'risposto') and (da in (p_nome, p_a) or a in (p_nome, p_a))) then
    raise exception 'C''è già uno scambio aperto';
  end if;
  insert into scambi (da, a, offerta, coin_da) values (p_nome, p_a, p_offerta, p_coin) returning id into nuovo;
  return nuovo;
end $$;

create function public.rispondi_scambio(p_nome text, p_password text, p_id bigint, p_risposta text, p_coin int) returns void
language plpgsql security definer set search_path = public as $$
declare s scambi;
begin
  perform _controlla(p_nome, p_password);
  select * into s from scambi where id = p_id for update;
  if not found or s.a <> p_nome or s.stato <> 'proposto' then raise exception 'Scambio non valido'; end if;
  if p_coin < 0 then raise exception 'Coin non validi'; end if;
  update scambi set risposta = p_risposta, coin_a = p_coin, stato = 'risposto' where id = p_id;
end $$;

create function public.chiudi_scambio(p_nome text, p_password text, p_id bigint, p_accetta boolean) returns void
language plpgsql security definer set search_path = public as $$
declare s scambi;
begin
  perform _controlla(p_nome, p_password);
  select * into s from scambi where id = p_id for update;
  if not found or p_nome not in (s.da, s.a) or s.stato not in ('proposto', 'risposto') then raise exception 'Scambio non valido'; end if;
  if p_accetta then
    if s.da <> p_nome or s.stato <> 'risposto' then raise exception 'Non puoi ancora accettare'; end if;
    update scambi set stato = 'fatto' where id = p_id;
    perform _notizia(s.da || ' e ' || s.a || ' hanno fatto uno scambio.');
  else
    update scambi set stato = 'annullato' where id = p_id;
  end if;
end $$;

-- ------------------------------------------------------------------ sfide tra giocatori
-- Tutti e due scelgono la mossa insieme, senza vedere quella dell'altro. Ogni telefono calcola il turno
-- con lo stesso seme, quindi il risultato è uguale per tutti e due.

create function public.proponi_sfida(p_nome text, p_password text, p_a text, p_squadra text) returns bigint
language plpgsql security definer set search_path = public as $$
declare io giocatori; nuovo bigint;
begin
  perform _controlla(p_nome, p_password);
  select * into io from giocatori where nome = p_nome;
  if not _online(p_a, io.zona) then raise exception '% non è online qui', p_a; end if;
  update sfide set stato = 'rifiutata' where stato = 'proposta' and da = p_nome;
  insert into sfide (da, a, squadra_da) values (p_nome, p_a, p_squadra) returning id into nuovo;
  return nuovo;
end $$;

create function public.rispondi_sfida(p_nome text, p_password text, p_id bigint, p_accetta boolean, p_squadra text) returns void
language plpgsql security definer set search_path = public as $$
declare s sfide;
begin
  perform _controlla(p_nome, p_password);
  select * into s from sfide where id = p_id for update;
  if not found or s.a <> p_nome or s.stato <> 'proposta' then raise exception 'Sfida non valida'; end if;
  if p_accetta then
    update sfide set stato = 'accettata', squadra_a = p_squadra, seme = floor(random() * 1e15)::bigint, aggiornato = now() where id = p_id;
  else
    update sfide set stato = 'rifiutata', aggiornato = now() where id = p_id;
  end if;
end $$;

create function public.sfida(p_nome text, p_password text, p_id bigint) returns json
language plpgsql security definer set search_path = public as $$
declare s sfide;
begin
  perform _controlla(p_nome, p_password);
  select * into s from sfide where id = p_id;
  if not found or p_nome not in (s.da, s.a) then raise exception 'Sfida non valida'; end if;
  return json_build_object('id', s.id, 'da', s.da, 'a', s.a, 'squadra_da', s.squadra_da, 'squadra_a', s.squadra_a,
    'stato', s.stato, 'seme', s.seme, 'mosse', s.mosse, 'vincitore', s.vincitore);
end $$;

create function public.mossa_sfida(p_nome text, p_password text, p_id bigint, p_turno int, p_azione text, p_qte double precision) returns json
language plpgsql security definer set search_path = public as $$
declare s sfide;
begin
  perform _controlla(p_nome, p_password);
  select * into s from sfide where id = p_id for update;
  if not found or p_nome not in (s.da, s.a) or s.stato <> 'accettata' then raise exception 'Sfida non valida'; end if;
  if position(E'\n' || p_turno || '|' || p_nome || '|' in E'\n' || s.mosse) = 0 then
    update sfide set mosse = mosse || p_turno || '|' || p_nome || '|' || replace(p_azione, E'\n', ' ') || '|' || p_qte || E'\n',
      aggiornato = now() where id = p_id;
  end if;
  return public.sfida(p_nome, p_password, p_id);
end $$;

create function public.fine_sfida(p_nome text, p_password text, p_id bigint, p_vincitore text) returns void
language plpgsql security definer set search_path = public as $$
declare s sfide;
begin
  perform _controlla(p_nome, p_password);
  select * into s from sfide where id = p_id for update;
  if not found or p_nome not in (s.da, s.a) then raise exception 'Sfida non valida'; end if;
  if s.stato = 'accettata' then
    update sfide set stato = 'finita', vincitore = p_vincitore, aggiornato = now() where id = p_id;
    if p_vincitore in (s.da, s.a) then
      perform _notizia(p_vincitore || ' ha vinto la sfida contro ' || case when p_vincitore = s.da then s.a else s.da end || '.');
    end if;
  end if;
end $$;

-- ------------------------------------------------------------------ permessi
-- L'app (ruolo anon) non tocca le tabelle e può chiamare solo le funzioni pubbliche.

revoke all on all tables in schema public from anon, authenticated;
revoke all on all sequences in schema public from anon, authenticated;
revoke execute on all functions in schema public from public, anon, authenticated;

grant execute on function
  public.accedi(text, text),
  public.salva_partita(text, text, text, bigint, text, bigint),
  public.stato(text, text, text, int, int),
  public.palestra(text, text, text),
  public.ritira(text, text, text),
  public.metti_difensore(text, text, text, text, text),
  public.togli_difensore(text, text, bigint),
  public.nutri(text, text, bigint, text),
  public.conquista(text, text, text, boolean),
  public.proponi_scambio(text, text, text, text, int),
  public.rispondi_scambio(text, text, bigint, text, int),
  public.chiudi_scambio(text, text, bigint, boolean),
  public.proponi_sfida(text, text, text, text),
  public.rispondi_sfida(text, text, bigint, boolean, text),
  public.sfida(text, text, bigint),
  public.mossa_sfida(text, text, bigint, int, text, double precision),
  public.fine_sfida(text, text, bigint, text)
to anon;
