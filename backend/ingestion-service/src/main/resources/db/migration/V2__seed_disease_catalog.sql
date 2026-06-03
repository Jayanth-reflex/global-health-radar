-- Global Health Radar — canonical disease catalog (idempotent seed).
-- The fixed registry keeps source-specific names from drifting into the data model.

insert into epi.disease (slug, name, category) values
    ('covid-19',  'COVID-19',      'respiratory'),
    ('influenza', 'Influenza',     'respiratory'),
    ('mpox',      'Mpox',          'viral'),
    ('cholera',   'Cholera',       'bacterial'),
    ('measles',   'Measles',       'vaccine-preventable'),
    ('polio',     'Poliomyelitis', 'vaccine-preventable')
on conflict (slug) do nothing;
