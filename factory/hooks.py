"""Minimal hooks for the verified two-input F-Cam build. Vendor classes stay on disk only."""
from pathlib import Path

BASE = "Lpreview/fcam/CameraBase;"
MAIN = "Lcom/microntek/frontview/MainActivity;"
GL = "Lcom/microntek/gl/GLFrameSurface;"

def once(text, before, after):
    if text.count(before) != 1:
        raise ValueError("Unexpected method structure: " + before)
    return text.replace(before, after)

def entry(text, method, lines):
    left, rest = text.split(".method " + method + "\n")
    locals_line, rest = rest.split("\n", 1)
    assert locals_line.strip().startswith(".locals ")
    return left + ".method " + method + "\n" + locals_line + "\n" + lines + "\n" + rest

def patch_tree(tree):
    package = tree / "smali/com/microntek/frontview"
    main = package / "MainActivity.smali"
    code = main.read_text("utf-8")
    assert code.count("Landroid/app/Activity;") == 9
    code = code.replace("Landroid/app/Activity;", BASE)
    code = entry(code, "protected onResume()V", f"""
    invoke-virtual {{p0}}, {BASE}->startViewer()Z
    move-result v0
    if-nez v0, :fcam_resume
    invoke-super {{p0}}, {BASE}->onResume()V
    return-void
    :fcam_resume""")
    for method in ("protected onStop()V", "private exit()V"):
        code = entry(code, method, f"    invoke-virtual {{p0}}, {BASE}->stopViewer()V")
    code = entry(code, "private setParameters(Ljava/lang/String;)V", f"""
    invoke-virtual {{p0, p1}}, {BASE}->allowCommand(Ljava/lang/String;)Z
    move-result v0
    if-nez v0, :fcam_allow
    return-void
    :fcam_allow""")
    code += f"""

.method protected enhancedTwoInputs()Z
    .locals 2
    iget-boolean v0, p0, {MAIN}->mIsCameraCnt:Z
    if-nez v0, :fcam_other
    iget-boolean v0, p0, {MAIN}->mFrontCameraSuppoet:Z
    if-eqz v0, :fcam_other
    return v0
    :fcam_other
    const/4 v0, 0x0
    return v0
.end method

.method protected enhancedReversing()Z
    .locals 2
    iget-object v0, p0, {MAIN}->mCarManager:Landroid/microntek/CarManager;
    const-string v1, "backview"
    invoke-virtual {{v0, v1}}, Landroid/microntek/CarManager;->getBooleanState(Ljava/lang/String;)Z
    move-result v0
    return v0
.end method

.method protected enhancedFront()Z
    .locals 1
    iget-boolean v0, p0, {MAIN}->mIsFront:Z
    return v0
.end method

.method protected enhancedChoose(Z)V
    .locals 0
    iput-boolean p1, p0, {MAIN}->mIsFront:Z
    return-void
.end method

.method protected enhancedResetSignal()V
    .locals 1
    const/4 v0, 0x1
    iput-boolean v0, p0, {MAIN}->mVideoSignal:Z
    invoke-direct {{p0}}, {MAIN}->updateSignalState()V
    return-void
.end method
"""
    main.write_bytes(code.encode())

    for num in (2, 3):
        listener = package / f"MainActivity${num}.smali"
        owner = MAIN[:-1] + f"${num};"
        code = entry(listener.read_text("utf-8"), "public onClick(Landroid/view/View;)V", f"""
    iget-object v0, p0, {owner}->this$0:{MAIN}
    const/4 v1, 0x{int(num == 3)}
    invoke-virtual {{v0, v1}}, {BASE}->permitTap(Z)Z
    move-result v0
    if-nez v0, :fcam_tap
    return-void
    :fcam_tap""")
        listener.write_bytes(code.encode())

    signal = package / "MainActivity$5.smali"
    marker = '    .local v4, "signal":Z'
    code = once(signal.read_text("utf-8"), marker, marker + f"""
    const-string v5, "signal"
    invoke-virtual {{v1, v5}}, Landroid/os/Bundle;->containsKey(Ljava/lang/String;)Z
    move-result v5
    if-eqz v5, :fcam_original
    iget-object v5, p0, Lcom/microntek/frontview/MainActivity$5;->this$0:{MAIN}
    invoke-virtual {{v5, v4}}, {BASE}->rearSignal(Z)V
    :fcam_original""")
    signal.write_bytes(code.encode())

    listener = package.parent / "gl/GLFrameSurface$1.smali"
    code = listener.read_text("utf-8")
    for marker, args in [("access$000", "v0, p1, p2"), ("access$100", "v0, v1, v1")]:
        call, = [l for l in code.splitlines() if GL + "->" + marker in l]
        insert = "    const/4 v1, 0x0\n" if marker == "access$100" else ""
        code = once(code, call, insert + f"    invoke-static {{{args}}}, {BASE}->frame(Landroid/view/View;II)V\n" + call)
    code = once(code, "OnFrameInterrupted()V\n    .locals 1", "OnFrameInterrupted()V\n    .locals 2")
    listener.write_bytes(code.encode())
