from html.parser import HTMLParser
from pathlib import Path
import sys

PAGE = Path("docs/free-tech-hub/index.html")

class HubParser(HTMLParser):
    def __init__(self):
        super().__init__()
        self.ids = set()
        self.categories = set()
        self.title_open = False
        self.title_text = []

    def handle_starttag(self, tag, attrs):
        attrs = dict(attrs)
        if "id" in attrs:
            if attrs["id"] in self.ids:
                raise ValueError(f"Duplicate id: {attrs['id']}")
            self.ids.add(attrs["id"])
        if tag == "button" and attrs.get("data-category"):
            self.categories.add(attrs["data-category"])
        if tag == "title":
            self.title_open = True

    def handle_endtag(self, tag):
        if tag == "title":
            self.title_open = False

    def handle_data(self, data):
        if self.title_open:
            self.title_text.append(data)

def main():
    if not PAGE.is_file():
        raise SystemExit(f"Missing page: {PAGE}")
    html = PAGE.read_text(encoding="utf-8")
    parser = HubParser()
    parser.feed(html)
    parser.close()

    required_ids = {"search", "filters", "count", "listings"}
    missing = required_ids - parser.ids
    if missing:
        raise SystemExit(f"Missing required element IDs: {', '.join(sorted(missing))}")
    required_categories = {"all", "ai", "cloud", "software", "vpn", "privacy"}
    if parser.categories != required_categories:
        raise SystemExit(f"Category filters mismatch: {sorted(parser.categories)}")
    if "AZi VPN" not in "".join(parser.title_text):
        raise SystemExit("Page title must contain AZi VPN")
    if "offers = []" not in html:
        raise SystemExit("New offers must remain unpublished until manually verified")
    print("Technology Hub HTML smoke checks passed.")

if __name__ == "__main__":
    main()
