# /trigger zs_larg set <largura da tela em pixels de GUI>  (janela em pixels ÷ escala da GUI)
scoreboard players operation @s zs_lw = @s zs_larg
scoreboard players set @s zs_larg 0
scoreboard players enable @s zs_larg
tellraw @s {"text":"HUD ajustado ao tamanho da sua tela.","color":"gray"}
function zs:hud
