"""Check mod packaging and verify that the downloaded artifact contains the scanned JAR."""
import argparse
import hashlib
from pathlib import Path, PurePosixPath
import zipfile

parser = argparse.ArgumentParser()
parser.add_argument("jar", type=Path)
parser.add_argument("--artifact", type=Path)
args = parser.parse_args()
source = Path("src/main/java")
resources = Path("src/main/resources")
classes = {
    p.relative_to(source).with_suffix("").as_posix()
    for p in source.rglob("*.java")
}
resource_names = {
    p.relative_to(resources).as_posix()
    for p in resources.rglob("*")
    if p.is_file()
}
allowed_metadata = {"META-INF/MANIFEST.MF"}

with zipfile.ZipFile(args.jar) as jar:
    assert jar.testzip() is None, "Corrupt JAR"
    entries = [e for e in jar.infolist() if not e.is_dir()]
    names = [e.filename for e in entries]
    assert len(names) == len(set(names)), "Duplicate JAR entries"
    for entry in entries:
        name = entry.filename
        path = PurePosixPath(name)
        assert not path.is_absolute() and ".." not in path.parts and "\\" not in name, name
        assert entry.file_size <= 16 * 1024 * 1024, "Unexpectedly large entry: " + name
        if name.endswith(".class"):
            outer = name[:-6].split("$", 1)[0]
            assert outer in classes, "Unexpected compiled class: " + name
            assert jar.read(entry)[:4] == b"\xca\xfe\xba\xbe", "Invalid class: " + name
        else:
            assert name in resource_names or name in allowed_metadata, "Unexpected resource: " + name
            if name in resource_names:
                assert jar.read(entry) == (resources / name).read_bytes(), "Resource differs from source: " + name
    assert "META-INF/mods.toml" in names, "Missing Forge metadata"
    assert all(c + ".class" in names for c in classes), "Missing compiled classes"
    print(f"JAR contents verified: {len(entries)} entries; only project classes and expected resources.")

if args.artifact:
    with zipfile.ZipFile(args.artifact) as artifact:
        assert artifact.testzip() is None, "Corrupt artifact ZIP"
        files = [e for e in artifact.infolist() if not e.is_dir()]
        assert len(files) == 1 and files[0].filename == args.jar.name, "Unexpected artifact contents"
        expected = hashlib.sha256(args.jar.read_bytes()).hexdigest()
        actual = hashlib.sha256(artifact.read(files[0])).hexdigest()
        assert actual == expected, "Uploaded JAR does not match scanned JAR"
        print("Uploaded JAR matches the scanned JAR byte-for-byte:", actual)
