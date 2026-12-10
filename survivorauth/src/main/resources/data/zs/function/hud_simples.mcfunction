# HUD só com texto (sem fonte do resource pack). Usado por quem tem a tag zs_simples (Bedrock).
data modify storage zs:hud ss set value ""
data modify storage zs:hud ii set value ""
execute if score @s zs_sangue matches 1.. run data modify storage zs:hud ss set value "  [SANGRANDO]"
execute if score @s zs_infec matches 1.. run data modify storage zs:hud ii set value "  [INFECTADO]"
title @s actionbar [{"text":"SEDE ","color":"#4fc3f7"},{"score":{"name":"@s","objective":"zs_sede"},"color":"#4fc3f7"},{"text":"%   ","color":"#4fc3f7"},{"text":"FRIO ","color":"#b3e5fc"},{"score":{"name":"@s","objective":"zs_tmp"},"color":"#b3e5fc"},{"text":"%","color":"#b3e5fc"},{"nbt":"ss","storage":"zs:hud","color":"#e53935","bold":true},{"nbt":"ii","storage":"zs:hud","color":"#7cb342","bold":true}]
