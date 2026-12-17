"""Copies the terms and privacy policy from ridgecast.app into shared/policies, as Markdown.

The copies are read in the apps, so the parts about the website are reworded by APP_WORDING. The
rest is word for word.

Run it after either page changes, and review the difference before committing:

    python3 shared/tools/update_policies.py

The apps ask users to agree again when the "Effective" line under the title changes, and not for any
other change. Only the tags that the pages use are supported, and any other stops the script.
"""

import re
import urllib.request
from html.parser import HTMLParser
from pathlib import Path

SITE = "https://ridgecast.app"
PAGES = {"terms": "terms.md", "privacy": "privacy.md"}
FOLDER = Path(__file__).resolve().parent.parent / "policies"

# The website's wording and the apps' wording, for each page. Each must be found exactly once, so a
# change to one of these sentences on the website stops the script until this is updated.
APP_WORDING = {
    "terms": [
        ("(sms:+18886880230), the RidgeCast app, and this website.", "(sms:+18886880230), and this app."),
        (
            f"The RidgeCast app or the [request page]({SITE}/request) writes the request for you.",
            "This app writes the request for you.",
        ),
        ("we'll update them in the app and on this page,", "we'll update them in this app and at ridgecast.app/terms,"),
    ],
    "privacy": [
        ("This policy covers the RidgeCast app and", "This policy covers this app and"),
        ("If you tap the location button in the app, it uses", "If you tap the location button, this app uses"),
        (
            "The app builds the request on your phone, and the request page on this site builds it in your "
            "browser. Neither sends anything to us;",
            "The app builds the request on your phone and sends nothing to us;",
        ),
        ("we'll update it in the app and on this page,", "we'll update it in this app and at ridgecast.app/privacy,"),
        ("we'll post it on this page before it takes effect.", "we'll post it at ridgecast.app/privacy before it takes effect."),
    ],
}

# how each kind of block starts in Markdown
BLOCKS = {"h1": "# ", "h2": "## ", "h3": "### ", "p": "", "li": "- "}


class PolicyParser(HTMLParser):
    """Collects the Markdown blocks inside <main>."""

    def __init__(self):
        super().__init__()
        self.blocks = []
        self.text = None  # the block being read
        self.start = ""
        self.link = None
        self.in_main = False

    def handle_starttag(self, tag, attrs):
        attrs = dict(attrs)
        if tag == "main":
            self.in_main = True
        elif not self.in_main or tag == "ul":
            pass
        elif tag in BLOCKS or (tag == "div" and attrs.get("class") == "notice"):
            self.start, self.text = BLOCKS.get(tag, "> "), ""
        elif tag == "strong":
            self.text += "**"
        elif tag == "a":
            href = attrs["href"]
            self.link = SITE + href if href.startswith("/") else href
            self.text += "["
        elif not (tag == "div" and attrs.get("class") == "card"):
            raise ValueError(f"unsupported tag: {tag} {attrs}")

    def handle_endtag(self, tag):
        if tag == "main":
            self.in_main = False
        elif not self.in_main or self.text is None:
            pass
        elif tag == "strong":
            self.text += "**"
        elif tag == "a":
            self.text += f"]({self.link})"
        elif tag in BLOCKS or tag == "div":
            self.blocks.append(self.start + re.sub(r"\s+", " ", self.text).strip())
            self.text = None

    def handle_data(self, data):
        if not self.in_main:
            return
        if self.text is not None:
            self.text += data
        elif data.strip():
            raise ValueError(f"text outside any block: {data.strip()!r}")


def to_markdown(page: str) -> str:
    parser = PolicyParser()
    parser.feed(page)
    blocks = parser.blocks
    if not (blocks[0].startswith("# ") and re.fullmatch(r"Effective [A-Z][a-z]+ \d{1,2}, \d{4}", blocks[1])):
        raise ValueError(f"expected a title and an effective date, but found {blocks[:2]}")
    return "\n\n".join(blocks) + "\n"


def for_apps(page: str, markdown: str) -> str:
    for website, app in APP_WORDING[page]:
        if markdown.count(website) != 1:
            raise ValueError(f"{page}: expected this once, so update APP_WORDING: {website!r}")
        markdown = markdown.replace(website, app)
    return markdown


def main():
    for page, file_name in PAGES.items():
        # the site refuses Python's default client name
        request = urllib.request.Request(f"{SITE}/{page}", headers={"User-Agent": "policy-updater/1.0"})
        with urllib.request.urlopen(request, timeout=30) as response:
            markdown = for_apps(page, to_markdown(response.read().decode("utf-8")))
        (FOLDER / file_name).write_text(markdown, encoding="utf-8")
        print(f"{file_name}: {markdown.splitlines()[2]}")


if __name__ == "__main__":
    main()
