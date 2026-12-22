// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT license.

package com.canoestudio.retrofuturecore.brigadier;

import com.canoestudio.retrofuturecore.brigadier.context.CommandContext;
import com.canoestudio.retrofuturecore.brigadier.exceptions.CommandSyntaxException;

@FunctionalInterface
public interface SingleRedirectModifier<S> {
    S apply(CommandContext<S> context) throws CommandSyntaxException;
}
