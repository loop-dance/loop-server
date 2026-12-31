-- ${flyway:timestamp}
-- 화면 확인용 예제. local과 dev에서만 읽는다. 첫 줄이 매번 달라져서 앱을 켤 때마다 다시 들어가고, 수업 날짜가 오늘에 맞춰진다.
-- 번호를 고정하고 이미 있으면 고친다. 그래서 다시 들어가도 예제 수업에 한 찜은 남는다.
set local timezone to 'Asia/Seoul'; -- 이 파일이 끝날 때까지 current_date와 localtimestamp가 한국 시각이다

insert into studios (id, region_id, name, address, instagram_url, logo_url) values
  (1, 2, '예제 댄스 성수점', '서울 성동구 예제로 1', 'https://www.instagram.com/example1/', 'https://images.example.com/studio1.webp'),
  (2, 4, '예제 댄스 홍대점', '서울 마포구 예제로 2', 'https://www.instagram.com/example2/', 'https://images.example.com/studio2.webp'),
  (3, 6, '로고 없는 학원', null, null, null)
on conflict (id) do update set region_id = excluded.region_id, name = excluded.name, address = excluded.address,
  instagram_url = excluded.instagram_url, logo_url = excluded.logo_url;

insert into songs (id, title_ko, title_en, artist_ko, artist_en) values
  (1, '예제 노래', 'Sample Song', '예제 가수', 'Sample Singer'),
  (2, null, 'English Only', null, 'Sample Band'),
  (3, '한글 제목만', null, '예제 그룹', null)
on conflict (id) do update set title_ko = excluded.title_ko, title_en = excluded.title_en,
  artist_ko = excluded.artist_ko, artist_en = excluded.artist_en;

insert into dancers (id, name_ko, name_en, instagram_url) values
  (1, '김예제', 'Kim Sample', 'https://www.instagram.com/dancer1/'),
  (2, null, 'Sample Lee', null),
  (3, '박 예제', null, 'https://www.instagram.com/dancer3/')
on conflict (id) do update set name_ko = excluded.name_ko, name_en = excluded.name_en, instagram_url = excluded.instagram_url;

insert into coupons (id, studio_id, discount_text, usage_guide, coupon_url, sold_out) values
  (1, 1, '첫 수업 5,000원 할인', '신청서에 쿠폰 이름을 적어 주세요.', 'https://coupon.example.com/1', false),
  (2, 2, '10% 할인', null, 'https://coupon.example.com/2', true)
on conflict (id) do update set studio_id = excluded.studio_id, discount_text = excluded.discount_text,
  usage_guide = excluded.usage_guide, coupon_url = excluded.coupon_url, sold_out = excluded.sold_out;

-- 1~10, 51: 상태와 빈 값을 하나씩 보여주는 수업
insert into lessons (id, studio_id, song_id, coupon_id, starts_at, ends_at, difficulty, price, refund_policy, image_url,
  apply_url, onsite_guide, closed, canceled, previous_starts_at, previous_ends_at, previous_dancer_names) values
  -- 1 보통 수업, 2 대강, 3 시간 변경, 4 대강과 시간 변경
  (1, 1, 1, 1, current_date + 1 + time '19:30', current_date + 1 + time '21:00', 2, 25000,
    e'하루 전까지 전액 환불\n당일은 환불되지 않습니다.', 'https://images.example.com/lesson1.webp', 'https://apply.example.com/1', null, false, false, null, null, null),
  (2, 1, 2, null, current_date + 1 + time '20:00', current_date + 1 + time '21:20', 3, 30000,
    null, null, 'https://apply.example.com/2', null, false, false, null, null, '김예제'),
  (3, 2, 3, 2, current_date + 2 + time '20:00', current_date + 2 + time '21:30', 1, 20000,
    null, null, 'http://apply.example.com/3', null, false, false, current_date + 2 + time '18:00', current_date + 2 + time '19:30', null),
  (4, 2, 1, null, current_date + 3 + time '17:00', current_date + 3 + time '18:30', 4, 28000,
    null, null, 'https://apply.example.com/4', null, false, false, current_date + 2 + time '17:00', current_date + 2 + time '18:30', '박 예제'),
  -- 5 휴강, 6 마감, 7 끝난 수업
  (5, 1, 1, null, current_date + 2 + time '19:00', current_date + 2 + time '20:30', 2, 25000,
    null, null, 'https://apply.example.com/5', null, false, true, null, null, null),
  (6, 1, 2, null, current_date + 3 + time '19:00', current_date + 3 + time '20:30', 5, 35000,
    null, null, 'https://apply.example.com/6', null, true, false, null, null, null),
  (7, 2, 3, null, current_date - 1 + time '19:00', current_date - 1 + time '20:30', 3, 25000,
    null, null, 'https://apply.example.com/7', null, false, false, null, null, null),
  -- 8 곡이 없는 코레오 수업, 9 가격과 난이도를 모르고 현장에서 접수하는 수업, 10 자정을 넘기는 무료 수업
  (8, 2, null, null, current_date + 4 + time '19:00', current_date + 4 + time '20:30', 4, 33000,
    null, null, 'https://apply.example.com/8', null, false, false, null, null, null),
  (9, 3, 1, null, current_date + 4 + time '14:00', current_date + 4 + time '15:00', null, null,
    null, null, null, '수업 30분 전부터 1층에서 접수합니다.', false, false, null, null, null),
  (10, 1, 2, null, current_date + 5 + time '23:00', current_date + 6 + time '00:30', 1, 0,
    null, null, 'https://apply.example.com/10', null, false, false, null, null, null),
  -- 51 삭제한 수업. 예제 회원의 찜 목록에만 보인다
  (51, 1, 3, null, current_date + 3 + time '20:00', current_date + 3 + time '21:30', 2, 25000,
    null, null, 'https://apply.example.com/51', null, false, false, null, null, null)
on conflict (id) do update set studio_id = excluded.studio_id, song_id = excluded.song_id, coupon_id = excluded.coupon_id,
  starts_at = excluded.starts_at, ends_at = excluded.ends_at, difficulty = excluded.difficulty, price = excluded.price,
  refund_policy = excluded.refund_policy, image_url = excluded.image_url, apply_url = excluded.apply_url,
  onsite_guide = excluded.onsite_guide, closed = excluded.closed, canceled = excluded.canceled,
  previous_starts_at = excluded.previous_starts_at, previous_ends_at = excluded.previous_ends_at,
  previous_dancer_names = excluded.previous_dancer_names, checked_at = excluded.checked_at, deleted_at = excluded.deleted_at;
update lessons set deleted_at = localtimestamp where id = 51;

-- 11~50: 목록을 이어 불러올 때 쓰는 보통 수업. 오늘부터 하루에 두 개씩 20일
insert into lessons (id, studio_id, song_id, starts_at, ends_at, difficulty, price, apply_url)
select id, 1 + id % 3, 1 + id % 3,
  current_date + (id - 11) / 2 + case when id % 2 = 1 then time '16:00' else time '19:00' end,
  current_date + (id - 11) / 2 + case when id % 2 = 1 then time '17:30' else time '20:30' end,
  1 + id % 5, 15000 + id % 5 * 5000, 'https://apply.example.com/' || id
from generate_series(11, 50) id
on conflict (id) do update set studio_id = excluded.studio_id, song_id = excluded.song_id, coupon_id = excluded.coupon_id,
  starts_at = excluded.starts_at, ends_at = excluded.ends_at, difficulty = excluded.difficulty, price = excluded.price,
  refund_policy = excluded.refund_policy, image_url = excluded.image_url, apply_url = excluded.apply_url,
  onsite_guide = excluded.onsite_guide, closed = excluded.closed, canceled = excluded.canceled,
  previous_starts_at = excluded.previous_starts_at, previous_ends_at = excluded.previous_ends_at,
  previous_dancer_names = excluded.previous_dancer_names, checked_at = excluded.checked_at, deleted_at = excluded.deleted_at;

-- 수업마다 댄서 한 명과 장르 하나(1~17). 1번과 4번 수업은 댄서가 두 명이다. 관리 API로 바꾸면 행 번호가 달라져서 지우고 다시 넣는다.
delete from lesson_dancers where lesson_id <= 51;
insert into lesson_dancers (lesson_id, dancer_id) select id, 1 + id % 3 from lessons where id <= 51;
insert into lesson_dancers (lesson_id, dancer_id) values (1, 1), (4, 1);
delete from lesson_genres where lesson_id <= 51;
insert into lesson_genres (lesson_id, genre_id) select id, 1 + id % 17 from lessons where id <= 51;

insert into banners (id, type, coupon_id, image_url, link_url, display_order, visible) values
  (1, 'COUPON', 1, 'https://images.example.com/banner1.webp', null, 1, true),
  (2, 'AD', null, 'https://images.example.com/banner2.webp', 'https://ad.example.com/', 2, true)
on conflict (id) do update set type = excluded.type, coupon_id = excluded.coupon_id, image_url = excluded.image_url,
  link_url = excluded.link_url, display_order = excluded.display_order, visible = excluded.visible;

insert into members (id, kakao_id, nickname, role, terms_agreed_at) values
  (1, 1, '예제 회원', 'MEMBER', localtimestamp), (2, 2, '예제 운영자', 'ADMIN', localtimestamp)
on conflict (id) do update set kakao_id = excluded.kakao_id, nickname = excluded.nickname,
  profile_image_url = excluded.profile_image_url, role = excluded.role, terms_agreed_at = excluded.terms_agreed_at;

insert into wishes (member_id, lesson_id) values (1, 51) on conflict do nothing;

-- 번호를 직접 적어 넣었으므로, 앱이 만들 번호를 모두 그 뒤로 옮긴다. 테이블이 늘어도 고칠 것이 없다.
do $$
declare name text;
begin
  for name in select table_name from information_schema.columns where table_schema = current_schema() and is_identity = 'YES' loop
    execute format('select setval(pg_get_serial_sequence(%L, ''id''), greatest((select max(id) from %I), 1))', name, name);
  end loop;
end $$;
