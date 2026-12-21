use std::path::PathBuf;

fn main() {
    let manifest = PathBuf::from(std::env::var("CARGO_MANIFEST_DIR").unwrap());
    let root = manifest.join("../../build/panchang-src/vendor/swisseph");
    let files = [
        "swecl.c", "swedate.c", "swehel.c", "swehouse.c", "swejpl.c",
        "swemmoon.c", "swemplan.c", "sweph.c", "swephlib.c",
    ];
    let mut build = cc::Build::new();
    for file in files {
        build.file(root.join(file));
    }
    build.include(&root).warnings(false).compile("swisseph");
    println!("cargo:rerun-if-changed={}", root.display());
}
