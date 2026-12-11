import os
import zipfile
import json
import re
import sqlite3

USFM_ORDER = [
    # Old Testament (39 books)
    ("GEN", "Genesis", "OLD"),
    ("EXO", "Exodus", "OLD"),
    ("LEV", "Leviticus", "OLD"),
    ("NUM", "Numbers", "OLD"),
    ("DEU", "Deuteronomy", "OLD"),
    ("JOS", "Joshua", "OLD"),
    ("JDG", "Judges", "OLD"),
    ("RUT", "Ruth", "OLD"),
    ("1SA", "1 Samuel", "OLD"),
    ("2SA", "2 Samuel", "OLD"),
    ("1KI", "1 Kings", "OLD"),
    ("2KI", "2 Kings", "OLD"),
    ("1CH", "1 Chronicles", "OLD"),
    ("2CH", "2 Chronicles", "OLD"),
    ("EZR", "Ezra", "OLD"),
    ("NEH", "Nehemiah", "OLD"),
    ("EST", "Esther", "OLD"),
    ("JOB", "Job", "OLD"),
    ("PSA", "Psalms", "OLD"),
    ("PRO", "Proverbs", "OLD"),
    ("ECC", "Ecclesiastes", "OLD"),
    ("SNG", "Song of Solomon", "OLD"),
    ("ISA", "Isaiah", "OLD"),
    ("JER", "Jeremiah", "OLD"),
    ("LAM", "Lamentations", "OLD"),
    ("EZK", "Ezekiel", "OLD"),
    ("DAN", "Daniel", "OLD"),
    ("HOS", "Hosea", "OLD"),
    ("JOL", "Joel", "OLD"),
    ("AMO", "Amos", "OLD"),
    ("OBA", "Obadiah", "OLD"),
    ("JON", "Jonah", "OLD"),
    ("MIC", "Micah", "OLD"),
    ("NAM", "Nahum", "OLD"),
    ("HAB", "Habakkuk", "OLD"),
    ("ZEP", "Zephaniah", "OLD"),
    ("HAG", "Haggai", "OLD"),
    ("ZEC", "Zechariah", "OLD"),
    ("MAL", "Malachi", "OLD"),
    # New Testament (27 books)
    ("MAT", "Matthew", "NEW"),
    ("MRK", "Mark", "NEW"),
    ("LUK", "Luke", "NEW"),
    ("JHN", "John", "NEW"),
    ("ACT", "Acts", "NEW"),
    ("ROM", "Romans", "NEW"),
    ("1CO", "1 Corinthians", "NEW"),
    ("2CO", "2 Corinthians", "NEW"),
    ("GAL", "Galatians", "NEW"),
    ("EPH", "Ephesians", "NEW"),
    ("PHP", "Philippians", "NEW"),
    ("COL", "Colossians", "NEW"),
    ("1TH", "1 Thessalonians", "NEW"),
    ("2TH", "2 Thessalonians", "NEW"),
    ("1TI", "1 Timothy", "NEW"),
    ("2TI", "2 Timothy", "NEW"),
    ("TIT", "Titus", "NEW"),
    ("PHM", "Philemon", "NEW"),
    ("HEB", "Hebrews", "NEW"),
    ("JAS", "James", "NEW"),
    ("1PE", "1 Peter", "NEW"),
    ("2PE", "2 Peter", "NEW"),
    ("1JN", "1 John", "NEW"),
    ("2JN", "2 John", "NEW"),
    ("3JN", "3 John", "NEW"),
    ("JUD", "Jude", "NEW"),
    ("REV", "Revelation", "NEW"),
]

OPENBIBLE_TO_USFM = {
    'Gen': 'GEN', 'Exod': 'EXO', 'Lev': 'LEV', 'Num': 'NUM', 'Deut': 'DEU',
    'Josh': 'JOS', 'Judg': 'JDG', 'Ruth': 'RUT', '1Sam': '1SA', '2Sam': '2SA',
    '1Kgs': '1KI', '2Kgs': '2KI', '1Chr': '1CH', '2Chr': '2CH', 'Ezra': 'EZR',
    'Neh': 'NEH', 'Esth': 'EST', 'Job': 'JOB', 'Ps': 'PSA', 'Prov': 'PRO',
    'Eccl': 'ECC', 'Song': 'SNG', 'Isa': 'ISA', 'Jer': 'JER', 'Lam': 'LAM',
    'Ezek': 'EZK', 'Dan': 'DAN', 'Hos': 'HOS', 'Joel': 'JOL', 'Amos': 'AMO',
    'Obad': 'OBA', 'Jonah': 'JON', 'Mic': 'MIC', 'Nah': 'NAM', 'Hab': 'HAB',
    'Zeph': 'ZEP', 'Hag': 'HAG', 'Zech': 'ZEC', 'Mal': 'MAL', 'Matt': 'MAT',
    'Mark': 'MRK', 'Luke': 'LUK', 'John': 'JHN', 'Acts': 'ACT', 'Rom': 'ROM',
    '1Cor': '1CO', '2Cor': '2CO', 'Gal': 'GAL', 'Eph': 'EPH', 'Phil': 'PHP',
    'Col': 'COL', '1Thess': '1TH', '2Thess': '2TH', '1Tim': '1TI', '2Tim': '2TI',
    'Titus': 'TIT', 'Phlm': 'PHM', 'Heb': 'HEB', 'Jas': 'JAS', '1Pet': '1PE',
    '2Pet': '2PE', '1John': '1JN', '2John': '2JN', '3John': '3JN', 'Jude': 'JUD',
    'Rev': 'REV'
}

NON_SCRIPTURE_PARA_MARKERS = {
    's', 's1', 's2', 's3', 's4', 'r', 'mr', 'ms', 'ms1', 'ms2',
    'sr', 'sp', 'cl', 'h', 'toc1', 'toc2', 'toc3', 'mt', 'mt1',
    'mt2', 'mt3', 'imt', 'ip', 'is'
}

def extract_text(node):
    if isinstance(node, str):
        return node
    if isinstance(node, dict):
        node_type = node.get('type')
        if node_type == 'note':
            return '' # Skip footnotes
        if node_type in ('verse', 'chapter', 'book', 'ref', 'char'):
            if 'content' in node:
                return ''.join(extract_text(c) for c in node['content'])
            return ''
        if 'content' in node:
            return ''.join(extract_text(c) for c in node['content'])
    if isinstance(node, list):
        return ''.join(extract_text(c) for c in node)
    return ''

class USJParser:
    def __init__(self):
        self.book_code = ''
        self.book_name = ''
        self.current_chapter = 0
        self.current_verse = 0
        self.verses = {} # (ch, v) -> list of text strings

    def parse_items(self, items):
        for item in items:
            if isinstance(item, dict):
                itype = item.get('type')
                imarker = item.get('marker')
                if itype == 'book':
                    self.book_code = item.get('code', '')
                elif itype == 'para':
                    if imarker in ('h', 'toc1', 'toc2') and not self.book_name:
                        txt = extract_text(item).strip()
                        if txt:
                            self.book_name = txt
                    if imarker in NON_SCRIPTURE_PARA_MARKERS:
                        continue
                    # Ensure space between scripture paragraph blocks
                    if self.current_chapter > 0 and self.current_verse > 0:
                        key = (self.current_chapter, self.current_verse)
                        self.verses.setdefault(key, []).append(' ')
                    if 'content' in item:
                        self.parse_items(item['content'])
                elif itype == 'chapter':
                    self.current_chapter = int(item.get('number', 0))
                    self.current_verse = 0
                elif itype == 'verse':
                    v_str = item.get('number', '0')
                    m = re.match(r'(\d+)', v_str)
                    if m:
                        self.current_verse = int(m.group(1))
                elif itype == 'note':
                    pass
                elif itype == 'char':
                    if self.current_chapter > 0 and self.current_verse > 0:
                        txt = extract_text(item)
                        key = (self.current_chapter, self.current_verse)
                        self.verses.setdefault(key, []).append(txt)
                else:
                    if 'content' in item:
                        self.parse_items(item['content'])
            elif isinstance(item, str):
                if self.current_chapter > 0 and self.current_verse > 0:
                    key = (self.current_chapter, self.current_verse)
                    self.verses.setdefault(key, []).append(item)

def parse_openbible_ref(ref_str):
    start_ref = ref_str.split('-')[0].strip()
    parts = start_ref.split('.')
    if len(parts) >= 3:
        b_abbr = parts[0]
        ch = parts[1]
        v = parts[2]
        if b_abbr in OPENBIBLE_TO_USFM:
            return f"{OPENBIBLE_TO_USFM[b_abbr]} {ch}:{v}"
    return None

def build_database():
    bsb_zip_path = r'C:/Users/Thomas/Downloads/BSB_usj.zip'
    xref_zip_path = r'C:/Users/Thomas/Downloads/cross-references.zip'

    project_root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    assets_dir = os.path.join(project_root, 'app', 'src', 'main', 'assets')
    os.makedirs(assets_dir, exist_ok=True)
    db_path = os.path.join(assets_dir, 'crossthreads.db')

    if os.path.exists(db_path):
        os.remove(db_path)

    print(f"Building SQLite database at: {db_path}")
    conn = sqlite3.connect(db_path)
    cursor = conn.cursor()

    # Create tables
    cursor.execute("""
    CREATE TABLE books (
        id TEXT PRIMARY KEY,
        name TEXT,
        testament TEXT,
        book_order INTEGER,
        total_chapters INTEGER
    );
    """)

    cursor.execute("""
    CREATE TABLE verses (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        book_id TEXT,
        chapter INTEGER,
        verse_number INTEGER,
        canonical_key TEXT,
        text TEXT
    );
    """)

    cursor.execute("""
    CREATE TABLE cross_references (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        from_key TEXT,
        to_key TEXT,
        votes INTEGER
    );
    """)

    # Parse BSB USJ files
    verses_inserted = 0
    with zipfile.ZipFile(bsb_zip_path) as z:
        for order, (code, default_name, testament) in enumerate(USFM_ORDER, start=1):
            filename = f"{code}.usj"
            if filename not in z.namelist():
                print(f"Warning: {filename} not found in zip!")
                continue

            with z.open(filename) as f:
                usj_data = json.load(f)
                parser = USJParser()
                parser.parse_items(usj_data.get('content', []))

                cleaned_verses = {}
                for (ch, v), text_list in parser.verses.items():
                    raw = ''.join(text_list)
                    cleaned = re.sub(r'\s+', ' ', raw).strip()
                    cleaned_verses[(ch, v)] = cleaned

                book_name = parser.book_name if parser.book_name else default_name
                total_chapters = max([ch for ch, v in cleaned_verses.keys()], default=0)

                cursor.execute(
                    "INSERT INTO books (id, name, testament, book_order, total_chapters) VALUES (?, ?, ?, ?, ?)",
                    (code, book_name, testament, order, total_chapters)
                )

                verse_rows = []
                for (ch, v), text in sorted(cleaned_verses.items()):
                    canonical_key = f"{code} {ch}:{v}"
                    verse_rows.append((code, ch, v, canonical_key, text))

                cursor.executemany(
                    "INSERT INTO verses (book_id, chapter, verse_number, canonical_key, text) VALUES (?, ?, ?, ?, ?)",
                    verse_rows
                )
                verses_inserted += len(verse_rows)

    # Parse Cross-References
    xrefs_inserted = 0
    xref_rows = []
    with zipfile.ZipFile(xref_zip_path) as z:
        with z.open('cross_references.txt') as f:
            for line_bytes in f:
                line = line_bytes.decode('utf-8', errors='ignore').strip()
                if not line or line.startswith('From Verse') or line.startswith('#'):
                    continue
                parts = line.split('\t')
                if len(parts) >= 3:
                    from_key = parse_openbible_ref(parts[0])
                    to_key = parse_openbible_ref(parts[1])
                    try:
                        votes = int(parts[2])
                    except ValueError:
                        votes = 0
                    if from_key and to_key:
                        xref_rows.append((from_key, to_key, votes))

    cursor.executemany(
        "INSERT INTO cross_references (from_key, to_key, votes) VALUES (?, ?, ?)",
        xref_rows
    )
    xrefs_inserted = len(xref_rows)

    # Create Indexes
    print("Creating database indexes...")
    cursor.execute("CREATE INDEX idx_verses_book_chapter ON verses(book_id, chapter);")
    cursor.execute("CREATE INDEX idx_verses_canonical_key ON verses(canonical_key);")
    cursor.execute("CREATE INDEX idx_xref_from_votes ON cross_references(from_key, votes DESC);")

    conn.commit()

    # Query counts for verification
    cursor.execute("SELECT COUNT(*) FROM books;")
    books_count = cursor.fetchone()[0]

    cursor.execute("SELECT COUNT(*) FROM verses;")
    verses_count = cursor.fetchone()[0]

    cursor.execute("SELECT COUNT(*) FROM cross_references;")
    xrefs_count = cursor.fetchone()[0]

    conn.close()

    db_size_mb = os.path.getsize(db_path) / (1024 * 1024)

    print("\n=== BUILD COMPLETE ===")
    print(f"Books inserted: {books_count}")
    print(f"Verses inserted: {verses_count}")
    print(f"Cross-references inserted: {xrefs_count}")
    print(f"Database size: {db_size_mb:.2f} MB")

if __name__ == "__main__":
    build_database()
