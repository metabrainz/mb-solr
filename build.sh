#!/usr/bin/env bash
#
# Build image from the currently checked out version of
# MusicBrainz Solr search server (mb-solr).
#
# Examples:
# - working tree at git tag v3.1.1 will build docker tag :3.1.1 only
# - working tree at git tag v3.1.1-rc.1 will build docker tag :3.1.1-rc.1 only
# - untagged working tree v3.1-1-gbfe66e3 will build docker tag 3.1.1-gbfe66e3 only
# - uncommitted/dirty working tree v3.1-dirty will build docker tag :3.1-dirty only
#
# This script is purposed for contributors.
#
# It is also called from `push.sh` which is for maintainers only.
#
# Usage:
#   $ ./build.sh

set -e -u -o pipefail

SCRIPT_NAME=$(basename "$0")
HELP=$(cat <<EOH
Usage: $SCRIPT_NAME [--help|--local-platform]

Options:
  --help                Print this help message

  --local-platform      Build image to run on the host platform only.
                        This is intended for local development and testing,
                        to skip building images for unnecessary targets.

                        Do not use it to build image for a public repository.

  Notes:
    For multi-platform builds, there are some prerequisites to the host; see:
    https://docs.docker.com/build/building/multi-platform/
EOH
)

output_option=''

if [[ $# -eq 0 ]]
then
  platform_option='--platform linux/arm64,linux/amd64'
elif [[ $# -gt 1 ]]
then
  echo >&2 "$SCRIPT_NAME: too many arguments"
  echo >&2 "Try '$SCRIPT_NAME --help' for usage."
  exit 64 # EX_USAGE
elif [[ $1 =~ -*h(elp)? ]]
then
  echo "$HELP"
  exit 0 # EX_OK
elif [[ $1 =~ --local-platform ]]
then
  platform_option=''
  output_option='--load'
else
  echo >&2 "$SCRIPT_NAME: unknown option: '$1'"
  echo >&2 "Try '$SCRIPT_NAME --help' for usage."
  exit 64 # EX_USAGE
fi

image_name='metabrainz/mb-solr'

cd "$(dirname "${BASH_SOURCE[0]}")/"

DOCKER_CMD=${DOCKER_CMD:-docker}
vcs_ref=`git describe --always --broken --dirty --tags`
version=${vcs_ref#v}

# enforce version format major.minor.patch if possible
if [[ $version =~ ^[0-9]+$ ]]; then
  version="${version}.0.0"
  echo "$0: appended .0.0 to version"
elif [[ $version =~ ^[0-9]+\.[0-9]+$ ]]; then
  version="${version}.0"
  echo "$0: appended .0 to version"
fi

tag=${version}
timestamp=`date -u +"%Y-%m-%dT%H:%M:%SZ"`

${DOCKER_CMD} buildx build \
  --build-arg MB_SOLR_VERSION=${version} \
  --build-arg BUILD_DATE=${timestamp} \
  --build-arg VCS_REF=${vcs_ref} \
  ${platform_option} \
  ${output_option} \
  --tag ${image_name}:${tag} . \
  2>&1 | tee ./"build-${version}-at-${timestamp}.log"
