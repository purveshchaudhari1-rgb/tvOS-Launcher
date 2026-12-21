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
    build.include(&root)
        .define("_GNU_SOURCE", None)
        .define("_LARGEFILE_SOURCE", None)
        .define("_FILE_OFFSET_BITS", Some("64"))
        .define("_POSIX_C_SOURCE", Some("200809L"))
        .warnings(false)
        .compile("swisseph");
    println!("cargo:rerun-if-changed={}", root.display());
}
