"""离线演示数据导入工具（不参与应用启动）。

读取同目录 data.md（从小红书整理的演示笔记），生成 INSERT 语句到
docs/generated/seed-posts.sql，供人工审阅后按需使用。

注意：
1. 表结构由 Flyway V1~V9 管理。不要再生成 src/main/resources/schema.sql：
   该文件不存在，Spring 也不会加载它（spring.sql.init.mode=never）。
2. 生成的 SQL 不要直接放进 db/migration，否则会破坏已执行迁移的 checksum；
   需要入库时请新增 V10/V11... 迁移版本。
3. user_id 固定为 1 是演示数据占位，正式数据应换成真实作者；
   category_id 由标题关键词粗略推断，同样只适用于演示。
"""

import csv
import os

BASE_DIR = os.path.dirname(os.path.abspath(__file__))
PROJECT_ROOT = os.path.abspath(os.path.join(BASE_DIR, '..', '..'))
DATA_FILE = os.path.join(BASE_DIR, 'data.md')
OUT_DIR = os.path.join(PROJECT_ROOT, 'docs', 'generated')
OUT_FILE = os.path.join(OUT_DIR, 'seed-posts.sql')


def process():
    sql_statements = []
    with open(DATA_FILE, 'r', encoding='utf-8') as f:
        reader = csv.reader(f, delimiter='\t')
        for row in reader:
            if not row or len(row) < 18:
                continue
            if row[0] == '笔记id':
                continue

            xhs_post_id = row[0].replace("'", "\\'")
            xhs_post_url = row[1].replace("'", "\\'")
            post_type = row[2].replace("'", "\\'")
            nickname = row[5].replace("'", "\\'")
            avatar_url = row[6].replace("'", "\\'")
            title = row[7].replace("'", "\\'")
            content = row[8].replace("'", "\\'")
            like_count = int(row[9]) if row[9].isdigit() else 0
            collect_count = int(row[10]) if row[10].isdigit() else 0
            comment_count = int(row[11]) if row[11].isdigit() else 0
            share_count = int(row[12]) if row[12].isdigit() else 0
            video_cover = row[13].replace("'", "\\'") if row[13] != 'None' else ''
            video_url = row[14].replace("'", "\\'") if row[14] != 'None' else ''
            images = row[15].replace("'", "\\'") if row[15] != 'None' else '[]'
            tags = row[16].replace("'", "\\'") if row[16] != 'None' else '[]'
            upload_time = row[17]
            ip_loc = row[18].replace("'", "\\'") if len(row) > 18 else ''

            category_id = 2
            if "西雅图" in title or "SSAT" in title or "租船" in title:
                category_id = 3
            elif "酒席" in title or "仙草" in title or "烤全猪" in title or "鸡" in title:
                category_id = 2
            elif "游戏" in title:
                category_id = 1

            sql = (
                "INSERT INTO `forum_post` "
                "(`category_id`, `user_id`, `title`, `content`, `view_count`, `reply_count`, "
                "`like_count`, `collect_count`, `share_count`, `post_type`, `xhs_post_id`, "
                "`xhs_post_url`, `author_nickname`, `author_avatar`, `video_cover_url`, "
                "`video_url`, `image_urls`, `tags`, `ip_location`, `create_time`) VALUES "
                f"({category_id}, 1, '{title}', '{content}', 0, {comment_count}, {like_count}, "
                f"{collect_count}, {share_count}, '{post_type}', '{xhs_post_id}', "
                f"'{xhs_post_url}', '{nickname}', '{avatar_url}', '{video_cover}', "
                f"'{video_url}', '{images}', '{tags}', '{ip_loc}', '{upload_time}');"
            )
            sql_statements.append(sql)

    os.makedirs(OUT_DIR, exist_ok=True)
    with open(OUT_FILE, 'w', encoding='utf-8') as out:
        out.write('-- 由 frontend/src/parse.py 生成的演示数据 INSERT（不参与 Flyway 迁移）\n')
        out.write('\n'.join(sql_statements))
        out.write('\n')
    print(f'generated {OUT_FILE} ({len(sql_statements)} statements)')


if __name__ == '__main__':
    process()
