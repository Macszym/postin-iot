package com.example.postin.core.designsystem.components.spacing

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.postin.core.designsystem.theme.Spacing

@Composable
fun ColumnScope.XXSSpacer() = Spacer(modifier = Modifier.height(Spacing.xxs))

@Composable
fun ColumnScope.XSSpacer() = Spacer(modifier = Modifier.height(Spacing.xs))

@Composable
fun ColumnScope.SmallSpacer() = Spacer(modifier = Modifier.height(Spacing.sm))

@Composable
fun ColumnScope.MediumSpacer() = Spacer(modifier = Modifier.height(Spacing.md))

@Composable
fun ColumnScope.LargeSpacer() = Spacer(modifier = Modifier.height(Spacing.lg))

@Composable
fun ColumnScope.XLargeSpacer() = Spacer(modifier = Modifier.height(Spacing.xl))

@Composable
fun ColumnScope.XXLargeSpacer() = Spacer(modifier = Modifier.height(Spacing.xxl))

@Composable
fun ColumnScope.FillSpacer() = Spacer(modifier = Modifier.weight(1f))

@Composable
fun RowScope.XXSSpacer() = Spacer(modifier = Modifier.width(Spacing.xxs))

@Composable
fun RowScope.XSSpacer() = Spacer(modifier = Modifier.width(Spacing.xs))

@Composable
fun RowScope.SmallSpacer() = Spacer(modifier = Modifier.width(Spacing.sm))

@Composable
fun RowScope.MediumSpacer() = Spacer(modifier = Modifier.width(Spacing.md))

@Composable
fun RowScope.LargeSpacer() = Spacer(modifier = Modifier.width(Spacing.lg))

@Composable
fun RowScope.XLargeSpacer() = Spacer(modifier = Modifier.width(Spacing.xl))

@Composable
fun RowScope.XXLargeSpacer() = Spacer(modifier = Modifier.width(Spacing.xxl))

@Composable
fun RowScope.FillSpacer() = Spacer(modifier = Modifier.weight(1f))

@Composable
fun XXSSpacer() = Spacer(modifier = Modifier.size(Spacing.xxs))

@Composable
fun XSSpacer() = Spacer(modifier = Modifier.size(Spacing.xs))

@Composable
fun SmallSpacer() = Spacer(modifier = Modifier.size(Spacing.sm))

@Composable
fun MediumSpacer() = Spacer(modifier = Modifier.size(Spacing.md))

@Composable
fun LargeSpacer() = Spacer(modifier = Modifier.size(Spacing.lg))

@Composable
fun XLargeSpacer() = Spacer(modifier = Modifier.size(Spacing.xl))

@Composable
fun XXLargeSpacer() = Spacer(modifier = Modifier.size(Spacing.xxl))