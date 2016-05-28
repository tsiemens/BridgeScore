#!/bin/sh

cd $(dirname $0)/../.git/hooks
ln -fs ../../githooks/pre-commit pre-commit
