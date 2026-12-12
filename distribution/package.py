"""Assemble a pinned Auram development overlay using its tested jars and committed resources."""

import argparse
import hashlib
import io
import json
from pathlib import Path
import subprocess
import tempfile
from zipfile import ZIP_DEFLATED, ZipFile, ZipInfo


HERE = Path(__file__).resolve().parent


def git(repo, *args):
    return subprocess.check_output(["git", "-C", str(repo), *args])


def resources(repo, revision, path, destination):
    data = git(repo, "archive", "--format=zip", revision, path)
    with ZipFile(io.BytesIO(data)) as source:
        return {
            destination + "/" + entry.filename.removeprefix(path + "/"): source.read(entry)
            for entry in source.infolist() if not entry.is_dir()
        }


def assemble(args):
    profile = json.loads(args.profile.read_text())
    revisions = profile["revisions"]
    cubism = HERE.parent
    files = resources(cubism, revisions["Cubism"], "datapacks", "optional-save-datapacks")
    shader = "minecraft/shaderpacks/AuramBliss"
    files.update(resources(args.pack, revisions["AuramBliss"], shader, shader))
    files["Cubism-LICENSE.txt"] = git(cubism, "show", revisions["Cubism"] + ":LICENSE")
    files["INSTALL.md"] = (HERE / "INSTALL.md").read_bytes()
    files["sources.json"] = args.profile.read_bytes()
    for name, digest in profile["mods"].items():
        data = (args.mods / name).read_bytes()
        actual = hashlib.sha256(data).hexdigest()
        if digest != actual:
            raise ValueError(f"{name} has SHA-256 {actual}, expected {digest} from {args.profile}")
        files["minecraft/mods/" + name] = data
    files["SHA256SUMS"] = "".join(
        f"{hashlib.sha256(data).hexdigest()}  {name}\n" for name, data in sorted(files.items())
    ).encode()
    target = args.output
    target.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=target.parent) as work:
        candidate = Path(work) / "overlay.zip"
        with ZipFile(candidate, "w") as archive:
            for name, data in sorted(files.items()):
                # A fixed member timestamp also makes two assemblies of the same inputs comparable.
                entry = ZipInfo(name, date_time=(1980, 1, 1, 0, 0, 0))
                entry.create_system = 3
                entry.external_attr = 0o100644 << 16
                archive.writestr(entry, data, compress_type=ZIP_DEFLATED, compresslevel=3)
        with ZipFile(candidate) as archive:
            for name, expected in files.items():
                if archive.read(name) != expected:
                    raise ValueError(f"Archive readback differs for {name}")
        candidate.replace(target)
    print(f"{hashlib.sha256(target.read_bytes()).hexdigest()}  {target}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--pack", required=True, type=Path, help="Auram pack Git checkout")
    parser.add_argument("--mods", required=True, type=Path, help="Directory with the release jars named in the profile")
    parser.add_argument("--profile", type=Path, default=HERE / "auram.json")
    parser.add_argument("--output", required=True, type=Path)
    assemble(parser.parse_args())
