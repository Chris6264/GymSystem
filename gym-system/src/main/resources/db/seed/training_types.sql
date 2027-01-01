INSERT INTO public.training_types (
    training_type_id,
    training_type_name
)
VALUES
    (1, 'Cardio'),
    (2, 'Strength'),
    (3, 'Yoga')
    ON CONFLICT (training_type_id) DO NOTHING;